'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import Hls from 'hls.js';
import {
  AlertCircle,
  Loader2,
  Maximize,
  Minimize,
  Pause,
  Play,
  RotateCcw,
  SlidersHorizontal,
  Volume2,
  VolumeX,
} from 'lucide-react';
import { PostVideo } from '../types';

interface QualityLevel {
  index: number;
  height: number;
}

interface WebkitVideoElement extends HTMLVideoElement {
  webkitEnterFullscreen?: () => void;
}

function formatDurationText(seconds: number): string {
  if (!Number.isFinite(seconds) || seconds < 0) return '0:00';
  const total = Math.floor(seconds);
  const hrs = Math.floor(total / 3600);
  const mins = Math.floor((total % 3600) / 60);
  const secs = total % 60;
  const paddedSecs = String(secs).padStart(2, '0');
  if (hrs > 0) {
    return `${hrs}:${String(mins).padStart(2, '0')}:${paddedSecs}`;
  }
  return `${mins}:${paddedSecs}`;
}

/**
 * 게시글에 첨부된 HLS 동영상을 재생합니다.
 * 브라우저 기본 controls는 내부 timeupdate(초당 3~4회) 주기로만 진행 막대를 갱신해 짧은 영상에서 끊겨 보이므로,
 * requestAnimationFrame 기반 커스텀 컨트롤 바를 사용해 주사율에 맞춰 진행 막대를 매끄럽게 표시합니다.
 */
export default function VideoPlayer({ video }: { video: PostVideo }) {
  const containerRef = useRef<HTMLElement>(null);
  const videoRef = useRef<HTMLVideoElement>(null);
  const hlsRef = useRef<Hls | null>(null);

  const trackRef = useRef<HTMLDivElement>(null);
  const playedFillRef = useRef<HTMLDivElement>(null);
  const bufferedFillRef = useRef<HTMLDivElement>(null);
  const thumbRef = useRef<HTMLDivElement>(null);
  const isScrubbingRef = useRef(false);
  const hideTimerRef = useRef<number | null>(null);

  const initialDuration = video.durationMs && video.durationMs > 0 ? video.durationMs / 1000 : 0;

  const [levels, setLevels] = useState<QualityLevel[]>([]);
  const [currentLevel, setCurrentLevel] = useState(-1);
  const [isPlaying, setIsPlaying] = useState(false);
  const [isEnded, setIsEnded] = useState(false);
  const [isBuffering, setIsBuffering] = useState(false);
  const [isMuted, setIsMuted] = useState(false);
  const [volume, setVolume] = useState(1);
  const [duration, setDuration] = useState(initialDuration);
  const [displaySecond, setDisplaySecond] = useState(0);
  const [isFullscreen, setIsFullscreen] = useState(false);
  const [controlsVisible, setControlsVisible] = useState(true);

  const isPlayable = video.state === 'COMPLETED' && !!video.masterUrl;

  const applyBarRatio = useCallback((ratio: number) => {
    const clamped = Math.min(1, Math.max(0, ratio));
    if (playedFillRef.current) {
      playedFillRef.current.style.transform = `scaleX(${clamped})`;
    }
    if (thumbRef.current) {
      thumbRef.current.style.left = `${clamped * 100}%`;
    }
  }, []);

  const applyBufferedRatio = useCallback((el: HTMLVideoElement, total: number) => {
    if (!bufferedFillRef.current || total <= 0 || el.buffered.length === 0) return;
    const end = el.buffered.end(el.buffered.length - 1);
    const clamped = Math.min(1, Math.max(0, end / total));
    bufferedFillRef.current.style.transform = `scaleX(${clamped})`;
  }, []);

  const scheduleHideControls = useCallback(() => {
    if (hideTimerRef.current !== null) {
      window.clearTimeout(hideTimerRef.current);
    }
    setControlsVisible(true);
    hideTimerRef.current = window.setTimeout(() => {
      if (!isScrubbingRef.current && videoRef.current && !videoRef.current.paused) {
        setControlsVisible(false);
      }
    }, 2500);
  }, []);

  useEffect(() => {
    return () => {
      if (hideTimerRef.current !== null) {
        window.clearTimeout(hideTimerRef.current);
      }
    };
  }, []);

  // HLS 소스 연결: 수동 화질 선택을 위해 MSE(ManagedMediaSource 포함)를 지원하는 브라우저는 hls.js를 우선 사용하고,
  // 지원하지 않는 모바일 환경(구형 iOS 등)만 네이티브 HLS로 폴백합니다.
  useEffect(() => {
    const el = videoRef.current;
    if (!el || !isPlayable || !video.masterUrl) return;

    const masterUrl = video.masterUrl;
    applyBarRatio(0);
    setDisplaySecond(0);
    setIsPlaying(false);
    setIsEnded(false);

    if (Hls.isSupported()) {
      const hls = new Hls();
      hlsRef.current = hls;
      hls.on(Hls.Events.MANIFEST_PARSED, () => {
        setLevels(hls.levels.map((level, index) => ({ index, height: level.height })));
      });
      hls.on(Hls.Events.ERROR, (_event, data) => {
        if (data.fatal && el.canPlayType('application/vnd.apple.mpegurl')) {
          hls.destroy();
          hlsRef.current = null;
          setLevels([]);
          el.src = masterUrl;
        }
      });
      hls.loadSource(masterUrl);
      hls.attachMedia(el);

      return () => {
        hls.destroy();
        hlsRef.current = null;
        setLevels([]);
      };
    }

    if (el.canPlayType('application/vnd.apple.mpegurl')) {
      el.src = masterUrl;
    }
  }, [isPlayable, video.masterUrl, applyBarRatio]);

  // 재생 중 모니터 주사율(rAF)에 맞춰 진행 막대와 타임코드를 매끄럽게 동기화합니다.
  useEffect(() => {
    const el = videoRef.current;
    if (!el || !isPlaying) return;

    let rafId = 0;
    const tick = () => {
      if (!isScrubbingRef.current) {
        const total =
          Number.isFinite(el.duration) && el.duration > 0 ? el.duration : initialDuration;
        if (total > 0) {
          applyBarRatio(el.currentTime / total);
          applyBufferedRatio(el, total);
        }
        const sec = Math.floor(el.currentTime);
        setDisplaySecond((prev) => (prev === sec ? prev : sec));
      }
      rafId = window.requestAnimationFrame(tick);
    };

    rafId = window.requestAnimationFrame(tick);
    return () => window.cancelAnimationFrame(rafId);
  }, [isPlaying, initialDuration, applyBarRatio, applyBufferedRatio]);

  useEffect(() => {
    const handleFullscreenChange = () => {
      setIsFullscreen(Boolean(document.fullscreenElement));
    };
    document.addEventListener('fullscreenchange', handleFullscreenChange);
    return () => document.removeEventListener('fullscreenchange', handleFullscreenChange);
  }, []);

  const togglePlay = useCallback(() => {
    const el = videoRef.current;
    if (!el) return;
    if (el.paused || el.ended) {
      if (el.ended) {
        el.currentTime = 0;
        applyBarRatio(0);
      }
      el.play().catch(() => {});
      scheduleHideControls();
    } else {
      el.pause();
      setControlsVisible(true);
    }
  }, [applyBarRatio, scheduleHideControls]);

  const toggleMute = useCallback(() => {
    const el = videoRef.current;
    if (!el) return;
    const nextMuted = !el.muted;
    el.muted = nextMuted;
    setIsMuted(nextMuted);
    if (!nextMuted && el.volume === 0) {
      el.volume = 0.7;
      setVolume(0.7);
    }
  }, []);

  const handleVolumeChange = (event: React.ChangeEvent<HTMLInputElement>) => {
    const el = videoRef.current;
    if (!el) return;
    const nextVolume = Number(event.target.value);
    el.volume = nextVolume;
    el.muted = nextVolume === 0;
    setVolume(nextVolume);
    setIsMuted(nextVolume === 0);
  };

  const toggleFullscreen = useCallback(() => {
    const container = containerRef.current;
    const el = videoRef.current as WebkitVideoElement | null;
    if (!container) return;

    if (document.fullscreenElement) {
      document.exitFullscreen().catch(() => {});
      return;
    }
    if (container.requestFullscreen) {
      container.requestFullscreen().catch(() => {});
    } else if (el?.webkitEnterFullscreen) {
      el.webkitEnterFullscreen();
    }
  }, []);

  const seekByClientX = useCallback(
    (clientX: number) => {
      const el = videoRef.current;
      const track = trackRef.current;
      if (!el || !track) return;

      const total = Number.isFinite(el.duration) && el.duration > 0 ? el.duration : duration;
      if (total <= 0) return;

      const rect = track.getBoundingClientRect();
      const ratio = Math.min(1, Math.max(0, (clientX - rect.left) / rect.width));
      const targetTime = ratio * total;

      el.currentTime = targetTime;
      setIsEnded(false);
      applyBarRatio(ratio);
      setDisplaySecond(Math.floor(targetTime));
    },
    [duration, applyBarRatio]
  );

  const handleTrackPointerDown = (event: React.PointerEvent<HTMLDivElement>) => {
    event.stopPropagation();
    isScrubbingRef.current = true;
    event.currentTarget.setPointerCapture(event.pointerId);
    seekByClientX(event.clientX);
  };

  const handleTrackPointerMove = (event: React.PointerEvent<HTMLDivElement>) => {
    if (!isScrubbingRef.current) return;
    seekByClientX(event.clientX);
  };

  const handleTrackPointerUp = (event: React.PointerEvent<HTMLDivElement>) => {
    if (!isScrubbingRef.current) return;
    isScrubbingRef.current = false;
    if (event.currentTarget.hasPointerCapture(event.pointerId)) {
      event.currentTarget.releasePointerCapture(event.pointerId);
    }
    scheduleHideControls();
  };

  const seekByOffset = useCallback(
    (deltaSeconds: number) => {
      const el = videoRef.current;
      if (!el) return;
      const total = Number.isFinite(el.duration) && el.duration > 0 ? el.duration : duration;
      if (total <= 0) return;
      const nextTime = Math.min(total, Math.max(0, el.currentTime + deltaSeconds));
      el.currentTime = nextTime;
      setIsEnded(false);
      applyBarRatio(nextTime / total);
      setDisplaySecond(Math.floor(nextTime));
      scheduleHideControls();
    },
    [duration, applyBarRatio, scheduleHideControls]
  );

  const handleKeyDown = (event: React.KeyboardEvent<HTMLElement>) => {
    if (event.target instanceof HTMLInputElement || event.target instanceof HTMLButtonElement) {
      if (event.key !== 'f' && event.key !== 'm') return;
    }
    if (event.key === ' ' || event.key === 'k') {
      event.preventDefault();
      togglePlay();
    } else if (event.key === 'ArrowLeft') {
      event.preventDefault();
      seekByOffset(-5);
    } else if (event.key === 'ArrowRight') {
      event.preventDefault();
      seekByOffset(5);
    } else if (event.key === 'm') {
      event.preventDefault();
      toggleMute();
    } else if (event.key === 'f') {
      event.preventDefault();
      toggleFullscreen();
    }
  };

  const handleQualityChange = (index: number) => {
    setCurrentLevel(index);
    if (hlsRef.current) {
      hlsRef.current.currentLevel = index;
    }
  };

  if (video.state === 'FAILED') {
    return (
      <Placeholder>
        <AlertCircle className="h-5 w-5 text-red-400" />
        <span>동영상 처리에 실패했습니다.</span>
      </Placeholder>
    );
  }

  if (!isPlayable) {
    return (
      <Placeholder>
        <Loader2 className="h-5 w-5 animate-spin text-indigo-500" />
        <span>동영상을 고화질 스트리밍용으로 변환하고 있습니다. 잠시 후 새로고침해 주세요.</span>
      </Placeholder>
    );
  }

  const showOverlay = controlsVisible || !isPlaying || isEnded;

  return (
    <figure
      ref={containerRef}
      tabIndex={0}
      onKeyDown={handleKeyDown}
      onMouseMove={scheduleHideControls}
      onMouseLeave={() => {
        if (isPlaying && !isScrubbingRef.current) {
          setControlsVisible(false);
        }
      }}
      className="group relative isolate mb-8 overflow-hidden rounded-2xl border border-gray-200/90 bg-black shadow-sm focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500 lg:mb-10"
    >
      <video
        ref={videoRef}
        playsInline
        poster={video.posterUrl ?? undefined}
        onClick={togglePlay}
        onDoubleClick={toggleFullscreen}
        onLoadedMetadata={(event) => {
          const d = event.currentTarget.duration;
          if (Number.isFinite(d) && d > 0) {
            setDuration(d);
          }
        }}
        onProgress={(event) => {
          const el = event.currentTarget;
          const total = Number.isFinite(el.duration) && el.duration > 0 ? el.duration : duration;
          applyBufferedRatio(el, total);
        }}
        onPlay={() => {
          setIsPlaying(true);
          setIsEnded(false);
          scheduleHideControls();
        }}
        onPause={() => {
          setIsPlaying(false);
          setControlsVisible(true);
        }}
        onEnded={() => {
          setIsPlaying(false);
          setIsEnded(true);
          setControlsVisible(true);
          applyBarRatio(1);
          if (duration > 0) {
            setDisplaySecond(Math.ceil(duration));
          }
        }}
        onWaiting={() => setIsBuffering(true)}
        onPlaying={() => setIsBuffering(false)}
        onCanPlay={() => setIsBuffering(false)}
        className="aspect-video w-full cursor-pointer bg-black object-contain"
      />

      {/* 버퍼링 스피너 */}
      {isBuffering && isPlaying && (
        <div className="pointer-events-none absolute inset-0 z-10 flex items-center justify-center">
          <span className="flex h-12 w-12 items-center justify-center rounded-full bg-black/50 text-white backdrop-blur-sm">
            <Loader2 className="h-6 w-6 animate-spin" />
          </span>
        </div>
      )}

      {/* 정지·종료 상태에서 중앙 재생 유도 버튼 */}
      {!isPlaying && (
        <button
          type="button"
          aria-label={isEnded ? '처음부터 다시 재생' : '동영상 재생'}
          onClick={togglePlay}
          className="absolute inset-0 z-10 flex items-center justify-center bg-black/15 transition-colors hover:bg-black/25"
        >
          <span className="flex h-14 w-14 items-center justify-center rounded-full bg-indigo-600/95 text-white shadow-lg backdrop-blur-sm transition-transform duration-200 hover:scale-105 sm:h-16 sm:w-16">
            {isEnded ? (
              <RotateCcw className="h-6 w-6 sm:h-7 sm:w-7" />
            ) : (
              <Play className="ml-1 h-6 w-6 fill-current sm:h-7 sm:w-7" />
            )}
          </span>
        </button>
      )}

      {/* 하단 커스텀 컨트롤 바 */}
      <div
        className={`absolute inset-x-0 bottom-0 z-20 bg-gradient-to-t from-black/85 via-black/45 to-transparent px-3.5 pb-3 pt-10 text-white transition-opacity duration-200 sm:px-4 sm:pb-3.5 ${
          showOverlay ? 'opacity-100' : 'pointer-events-none opacity-0'
        }`}
      >
        {/* 주사율 동기화 시크 바 (클릭·드래그 탐색 지원) */}
        <div
          ref={trackRef}
          role="slider"
          tabIndex={0}
          aria-label="재생 위치 탐색"
          aria-valuemin={0}
          aria-valuemax={Math.round(duration)}
          aria-valuenow={displaySecond}
          onPointerDown={handleTrackPointerDown}
          onPointerMove={handleTrackPointerMove}
          onPointerUp={handleTrackPointerUp}
          onPointerCancel={handleTrackPointerUp}
          onKeyDown={(event) => {
            if (event.key === 'ArrowLeft') {
              event.preventDefault();
              event.stopPropagation();
              seekByOffset(-5);
            } else if (event.key === 'ArrowRight') {
              event.preventDefault();
              event.stopPropagation();
              seekByOffset(5);
            }
          }}
          className="group/track relative mb-2.5 flex h-4 cursor-pointer touch-none select-none items-center"
        >
          <div className="relative h-1 w-full overflow-hidden rounded-full bg-white/25 transition-[height] duration-150 group-hover/track:h-1.5">
            <div
              ref={bufferedFillRef}
              className="absolute inset-0 origin-left bg-white/35 will-change-transform"
              style={{ transform: 'scaleX(0)' }}
            />
            <div
              ref={playedFillRef}
              className="absolute inset-0 origin-left bg-indigo-500 will-change-transform"
              style={{ transform: 'scaleX(0)' }}
            />
          </div>
          <div
            ref={thumbRef}
            style={{ left: '0%' }}
            className="pointer-events-none absolute top-1/2 h-3 w-3 -translate-x-1/2 -translate-y-1/2 scale-0 rounded-full bg-white shadow transition-transform duration-150 group-hover/track:scale-100"
          />
        </div>

        {/* 하단 버튼 행 */}
        <div className="flex items-center justify-between gap-2 text-xs">
          <div className="flex items-center gap-2 sm:gap-3">
            <button
              type="button"
              onClick={togglePlay}
              aria-label={isPlaying ? '일시정지' : isEnded ? '다시 재생' : '재생'}
              className="flex h-7 w-7 items-center justify-center rounded-lg text-white/90 transition-colors hover:bg-white/15 hover:text-white"
            >
              {isPlaying ? (
                <Pause className="h-4 w-4 fill-current" />
              ) : isEnded ? (
                <RotateCcw className="h-4 w-4" />
              ) : (
                <Play className="h-4 w-4 fill-current" />
              )}
            </button>

            <div className="group/vol flex items-center gap-1.5">
              <button
                type="button"
                onClick={toggleMute}
                aria-label={isMuted ? '음소거 해제' : '음소거'}
                className="flex h-7 w-7 items-center justify-center rounded-lg text-white/90 transition-colors hover:bg-white/15 hover:text-white"
              >
                {isMuted || volume === 0 ? (
                  <VolumeX className="h-4 w-4" />
                ) : (
                  <Volume2 className="h-4 w-4" />
                )}
              </button>
              <input
                type="range"
                min={0}
                max={1}
                step={0.05}
                value={isMuted ? 0 : volume}
                aria-label="음량 조절"
                onChange={handleVolumeChange}
                className="hidden h-1 w-16 cursor-pointer accent-indigo-400 sm:block"
              />
            </div>

            <span className="select-none font-mono text-[11px] tabular-nums text-white/90 sm:text-xs">
              {formatDurationText(displaySecond)} / {formatDurationText(duration)}
            </span>
          </div>

          <div className="flex items-center gap-2">
            {levels.length > 1 && (
              <div className="flex items-center gap-1.5">
                <span className="hidden items-center gap-1 text-[11px] font-medium text-white/80 sm:inline-flex">
                  <SlidersHorizontal className="h-3 w-3" />
                  화질
                </span>
                <div
                  role="group"
                  aria-label="화질 선택"
                  className="flex items-center gap-0.5 rounded-lg border border-white/15 bg-black/65 p-0.5 backdrop-blur-sm"
                >
                  <button
                    type="button"
                    onClick={() => handleQualityChange(-1)}
                    className={`rounded-md px-2 py-0.5 text-[11px] font-medium transition-colors ${
                      currentLevel === -1
                        ? 'bg-indigo-600 text-white'
                        : 'text-white/80 hover:text-white'
                    }`}
                  >
                    자동
                  </button>
                  {levels.map((level) => (
                    <button
                      key={level.index}
                      type="button"
                      onClick={() => handleQualityChange(level.index)}
                      className={`rounded-md px-2 py-0.5 text-[11px] font-medium transition-colors ${
                        currentLevel === level.index
                          ? 'bg-indigo-600 text-white'
                          : 'text-white/80 hover:text-white'
                      }`}
                    >
                      {level.height}p
                    </button>
                  ))}
                </div>
              </div>
            )}

            <button
              type="button"
              onClick={toggleFullscreen}
              aria-label={isFullscreen ? '전체화면 종료' : '전체화면'}
              className="flex h-7 w-7 items-center justify-center rounded-lg text-white/90 transition-colors hover:bg-white/15 hover:text-white"
            >
              {isFullscreen ? <Minimize className="h-4 w-4" /> : <Maximize className="h-4 w-4" />}
            </button>
          </div>
        </div>
      </div>
    </figure>
  );
}

function Placeholder({ children }: { children: React.ReactNode }) {
  return (
    <div className="mb-8 flex aspect-video w-full items-center justify-center gap-2.5 rounded-2xl border border-gray-200/80 bg-gray-50 px-6 text-center text-sm text-gray-600 lg:mb-10">
      {children}
    </div>
  );
}
