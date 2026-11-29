'use client';

import { useEffect, useRef, useState } from 'react';
import Hls from 'hls.js';
import { AlertCircle, Film, Loader2, SlidersHorizontal } from 'lucide-react';
import { PostVideo } from '../types';

interface QualityLevel {
  index: number;
  height: number;
}

/**
 * 게시글에 첨부된 HLS 동영상을 재생합니다.
 * Safari(iOS 포함)는 네이티브 HLS로 재생하고, 그 외 브라우저(Chrome·Firefox·Edge)는
 * hls.js와 MSE를 통해 재생하며 수동 화질 선택(기본값 자동 ABR)을 지원합니다.
 */
export default function VideoPlayer({ video }: { video: PostVideo }) {
  const videoRef = useRef<HTMLVideoElement>(null);
  const hlsRef = useRef<Hls | null>(null);
  const [levels, setLevels] = useState<QualityLevel[]>([]);
  // -1은 자동 화질(ABR)을 의미합니다.
  const [currentLevel, setCurrentLevel] = useState(-1);

  const isPlayable = video.state === 'COMPLETED' && !!video.masterUrl;

  useEffect(() => {
    const el = videoRef.current;
    if (!el || !isPlayable || !video.masterUrl) return;

    // Safari와 iOS 환경은 네이티브 HLS 재생을 지원하므로 hls.js 없이 바로 연결합니다.
    if (el.canPlayType('application/vnd.apple.mpegurl')) {
      el.src = video.masterUrl;
      return;
    }

    if (!Hls.isSupported()) return;

    const hls = new Hls();
    hlsRef.current = hls;
    hls.loadSource(video.masterUrl);
    hls.attachMedia(el);
    hls.on(Hls.Events.MANIFEST_PARSED, () => {
      setLevels(hls.levels.map((level, index) => ({ index, height: level.height })));
    });

    return () => {
      hls.destroy();
      hlsRef.current = null;
      setLevels([]);
    };
  }, [isPlayable, video.masterUrl]);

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

  return (
    <figure className="mb-8 overflow-hidden rounded-2xl border border-gray-200/90 bg-slate-950 shadow-sm lg:mb-10">
      <video
        ref={videoRef}
        controls
        playsInline
        poster={video.posterUrl ?? undefined}
        className="aspect-video w-full bg-black"
      />
      {levels.length > 1 && (
        <figcaption className="flex flex-wrap items-center justify-between gap-2 border-t border-slate-800 bg-slate-900/95 px-4 py-2 text-xs text-slate-300">
          <span className="inline-flex items-center gap-1.5 text-slate-400">
            <Film className="h-3.5 w-3.5" />
            첨부 동영상
          </span>
          <div className="flex items-center gap-1.5">
            <span className="inline-flex items-center gap-1 text-slate-400">
              <SlidersHorizontal className="h-3 w-3" />
              화질
            </span>
            <div className="flex items-center gap-1 rounded-lg bg-slate-800/90 p-0.5">
              <button
                type="button"
                onClick={() => handleQualityChange(-1)}
                className={`rounded-md px-2 py-0.5 text-[11px] font-medium transition-colors ${
                  currentLevel === -1
                    ? 'bg-indigo-600 text-white'
                    : 'text-slate-300 hover:text-white'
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
                      : 'text-slate-300 hover:text-white'
                  }`}
                >
                  {level.height}p
                </button>
              ))}
            </div>
          </div>
        </figcaption>
      )}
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
