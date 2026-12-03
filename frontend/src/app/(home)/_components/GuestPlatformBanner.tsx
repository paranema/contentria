'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import Image from 'next/image';
import Link from 'next/link';
import {
  ArrowRight,
  BookOpen,
  CheckCheck,
  Coffee,
  Film,
  Heart,
  MessageCircle,
  Play,
  Sparkles,
} from 'lucide-react';
import { PATHS } from '@/shared/constants/paths';

interface HeroSlide {
  id: 'essay' | 'video' | 'coffeechat';
  label: string;
  leadBefore: string;
  leadHighlight: string;
  leadAfter: string;
  description: string;
  durationMs: number;
}

const HERO_SLIDES: HeroSlide[] = [
  {
    id: 'essay',
    label: '글과 기록',
    leadBefore: '오래 남기고 싶은 ',
    leadHighlight: '깊이 있는 글과 일상',
    leadAfter: '을 차곡차곡 기록하세요.',
    description:
      '독서 노트, 여행기, 취향 기록까지 주제별 블로그에 담아 나만의 이야기를 쌓아갈 수 있습니다.',
    durationMs: 4800,
  },
  {
    id: 'video',
    label: '동영상 이야기',
    leadBefore: '글만으로는 다 담기 어려운 ',
    leadHighlight: '생생한 동영상 이야기',
    leadAfter: '를 함께 전하세요.',
    description:
      '직접 담은 풍경과 일상의 순간을 글 상단에 바로 올려 현장감과 여운을 함께 전달합니다.',
    durationMs: 6800,
  },
  {
    id: 'coffeechat',
    label: '1:1 커피챗',
    leadBefore: '읽던 글에서 바로 이어지는 ',
    leadHighlight: '따뜻한 1:1 커피챗',
    leadAfter: '으로 독자와 만나세요.',
    description:
      '외부 오픈채팅이나 별도 신청 폼 없이 블로그 안에서 독자의 질문과 제안을 반갑게 맞이합니다.',
    durationMs: 5000,
  },
];

const VIDEO_TOTAL_SECONDS = 6;

function formatShortTime(seconds: number): string {
  const clamped = Math.max(0, Math.min(VIDEO_TOTAL_SECONDS, Math.floor(seconds)));
  return `0:0${clamped}`;
}

/**
 * 비로그인 방문자에게 글·동영상·1:1 커피챗의 3가지 핵심 경험을 시그니처 인디고 톤과 입체 카드 순환으로 보여주는 상단 히어로 배너입니다.
 */
export default function GuestPlatformBanner() {
  const [activeIndex, setActiveIndex] = useState(0);
  const [isPaused, setIsPaused] = useState(false);
  const [prefersReducedMotion, setPrefersReducedMotion] = useState(false);
  const [videoSecond, setVideoSecond] = useState(0);
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const progressBarRef = useRef<HTMLDivElement | null>(null);

  const advanceSlide = useCallback(() => {
    setActiveIndex((prev) => (prev + 1) % HERO_SLIDES.length);
  }, []);

  useEffect(() => {
    const mediaQuery = window.matchMedia('(prefers-reduced-motion: reduce)');
    setPrefersReducedMotion(mediaQuery.matches);
    const handleChange = (event: MediaQueryListEvent) => setPrefersReducedMotion(event.matches);
    mediaQuery.addEventListener('change', handleChange);
    return () => mediaQuery.removeEventListener('change', handleChange);
  }, []);

  // 동영상 카드가 전면(index 1)에 오면 처음부터 재생하고, 모니터 주사율(rAF)에 맞춰 진행 바를 매끄럽게 갱신합니다.
  useEffect(() => {
    const video = videoRef.current;
    const setBarScale = (ratio: number) => {
      if (progressBarRef.current) {
        progressBarRef.current.style.transform = `scaleX(${ratio})`;
      }
    };

    if (!video) return;

    if (activeIndex !== 1 || prefersReducedMotion) {
      video.pause();
      setBarScale(0);
      setVideoSecond(0);
      return;
    }

    video.currentTime = 0;
    setBarScale(0);
    setVideoSecond(0);

    const playPromise = video.play();
    if (playPromise !== undefined) {
      playPromise.catch(() => {
        // 브라우저 정책으로 자동 재생이 제한된 경우 슬라이드 타이머가 다음 카드로 넘깁니다.
      });
    }

    let rafId = 0;
    const syncProgress = () => {
      const duration =
        Number.isFinite(video.duration) && video.duration > 0
          ? video.duration
          : VIDEO_TOTAL_SECONDS;
      const ratio = Math.min(1, Math.max(0, video.currentTime / duration));
      setBarScale(ratio);

      const sec = Math.min(VIDEO_TOTAL_SECONDS, Math.floor(video.currentTime));
      setVideoSecond((prev) => (prev === sec ? prev : sec));

      rafId = window.requestAnimationFrame(syncProgress);
    };

    rafId = window.requestAnimationFrame(syncProgress);

    return () => {
      window.cancelAnimationFrame(rafId);
    };
  }, [activeIndex, prefersReducedMotion]);

  // 활성 슬라이드 유지 시간마다 다음 카드로 자동 순환합니다.
  useEffect(() => {
    if (isPaused || prefersReducedMotion) return;
    const currentSlide = HERO_SLIDES[activeIndex];
    const timer = window.setTimeout(advanceSlide, currentSlide.durationMs);
    return () => window.clearTimeout(timer);
  }, [activeIndex, isPaused, prefersReducedMotion, advanceSlide]);

  const activeSlide = HERO_SLIDES[activeIndex];

  const cardMotionClass = (cardIndex: number): string => {
    const slot = (cardIndex - activeIndex + HERO_SLIDES.length) % HERO_SLIDES.length;
    if (slot === 0) {
      return 'z-30 translate-x-0 translate-y-0 scale-100 opacity-100 shadow-[0_22px_45px_-12px_rgba(30,27,75,0.55)]';
    }
    if (slot === 1) {
      return 'z-20 translate-x-7 sm:translate-x-12 -translate-y-4 scale-[0.88] opacity-75 hover:opacity-90 cursor-pointer shadow-xl shadow-indigo-950/30';
    }
    return 'z-10 -translate-x-7 sm:-translate-x-12 translate-y-3 scale-[0.84] opacity-55 hover:opacity-80 cursor-pointer shadow-lg shadow-indigo-950/25';
  };

  const handleCardClick = (cardIndex: number) => {
    if (cardIndex !== activeIndex) {
      setActiveIndex(cardIndex);
    }
  };

  return (
    <section
      aria-label="Contentria 소개 배너"
      onMouseEnter={() => setIsPaused(true)}
      onMouseLeave={() => setIsPaused(false)}
      onFocusCapture={() => setIsPaused(true)}
      onBlurCapture={() => setIsPaused(false)}
      className="relative isolate mb-9 overflow-hidden rounded-3xl border border-indigo-500/30 bg-gradient-to-br from-indigo-600 via-[#4940DF] to-indigo-700 px-6 py-7 text-white shadow-md shadow-indigo-950/10 sm:px-9 sm:py-8 lg:px-11 lg:py-9"
    >
      {/* 시그니처 인디고 톤 안에서 입체감만 더하는 단일 계열 광원 장식 */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute -left-16 -top-24 h-72 w-72 rounded-full bg-white/15 blur-3xl"
      />
      <div
        aria-hidden="true"
        className="pointer-events-none absolute -bottom-28 right-8 h-80 w-80 rounded-full bg-indigo-950/35 blur-3xl"
      />

      <div className="relative grid grid-cols-1 items-center gap-8 lg:grid-cols-[1.08fr_0.92fr] lg:gap-6">
        {/* 좌측: 반투명 흰색과 순백색 명도 대비만으로 강조하는 슬라이드 연동 문구 */}
        <div className="flex flex-col items-start">
          <span className="inline-flex items-center gap-1.5 rounded-full border border-white/25 bg-white/10 px-3 py-1 text-xs font-medium text-white backdrop-blur-sm">
            <Sparkles className="h-3.5 w-3.5 text-white" />
            <span>독립 창작자와 독자가 만나는 공간</span>
          </span>

          <h2 className="mt-4 min-h-[4.25rem] break-keep text-2xl font-semibold leading-[1.32] tracking-tight text-indigo-100/75 sm:min-h-[4.75rem] sm:text-[1.75rem] lg:text-[1.9rem]">
            {activeSlide.leadBefore}
            <span className="font-extrabold text-white">{activeSlide.leadHighlight}</span>
            {activeSlide.leadAfter}
          </h2>

          <p className="mt-2.5 max-w-xl break-keep text-xs leading-relaxed text-indigo-100/90 sm:text-sm">
            {activeSlide.description}
          </p>

          <div className="mt-6 flex flex-wrap items-center gap-3">
            <Link
              href={PATHS.SIGNUP}
              className="inline-flex items-center justify-center gap-2 rounded-xl bg-white px-5 py-2.5 text-xs font-bold text-indigo-700 shadow-sm transition hover:bg-indigo-50 sm:text-sm"
            >
              <span>블로그 시작하기</span>
              <ArrowRight className="h-4 w-4" />
            </Link>

            <div
              role="tablist"
              aria-label="주요 경험 미리보기 선택"
              className="flex items-center gap-1 rounded-xl border border-white/15 bg-indigo-950/25 p-1 backdrop-blur-sm"
            >
              {HERO_SLIDES.map((slide, idx) => {
                const isSelected = idx === activeIndex;
                return (
                  <button
                    key={slide.id}
                    type="button"
                    role="tab"
                    aria-selected={isSelected}
                    onClick={() => setActiveIndex(idx)}
                    className={`rounded-lg px-2.5 py-1.5 text-[11px] font-semibold transition-all sm:px-3 sm:text-xs ${
                      isSelected
                        ? 'bg-white text-indigo-700 shadow-sm'
                        : 'text-indigo-100/80 hover:text-white'
                    }`}
                  >
                    {slide.label}
                  </button>
                );
              })}
            </div>
          </div>
        </div>

        {/* 우측: 3단 입체 순환 카드 스택 */}
        <div className="relative mx-auto flex h-[250px] w-full max-w-[390px] items-center justify-center sm:h-[270px]">
          {/* 카드 1: 글과 기록 (에세이·독서 노트) */}
          <div
            onClick={() => handleCardClick(0)}
            aria-hidden={activeIndex !== 0}
            className={`absolute w-[268px] overflow-hidden rounded-2xl border border-white/90 bg-white text-gray-900 transition-all duration-700 ease-out sm:w-[296px] ${cardMotionClass(0)}`}
          >
            <div className="relative h-28 w-full overflow-hidden sm:h-32">
              <Image
                src="/images/hero-essay-cover.jpg"
                alt="창가 테이블 위의 드립 커피와 독서 노트"
                fill
                sizes="300px"
                priority
                className="object-cover"
              />
              <span className="absolute left-3 top-2.5 inline-flex items-center gap-1 rounded-full bg-black/55 px-2.5 py-0.5 text-[10px] font-medium text-white backdrop-blur-sm">
                <BookOpen className="h-3 w-3" />
                일요일 아침의 서재
              </span>
            </div>
            <div className="p-3.5 sm:p-4">
              <p className="line-clamp-1 text-xs font-bold tracking-tight text-gray-900 sm:text-sm">
                천천히 읽고 오래 남기는 독서 노트의 힘
              </p>
              <p className="mt-1.5 line-clamp-2 border-l-2 border-indigo-500 pl-2.5 text-[11px] leading-relaxed text-gray-600">
                밑줄 그은 문장 하나가 계절을 건너 다시 나를 붙잡아 줄 때가 있습니다.
              </p>
              <div className="mt-2.5 flex items-center justify-between text-[10px] text-gray-400">
                <span>독서 · 에세이</span>
                <span className="inline-flex items-center gap-2 text-gray-500">
                  <span className="inline-flex items-center gap-0.5">
                    <Heart className="h-3 w-3 text-indigo-500" /> 48
                  </span>
                  <span className="inline-flex items-center gap-0.5">
                    <MessageCircle className="h-3 w-3" /> 12
                  </span>
                </span>
              </div>
            </div>
          </div>

          {/* 카드 2: 동영상 포스트 (차례가 되면 자동 재생) */}
          <div
            onClick={() => handleCardClick(1)}
            aria-hidden={activeIndex !== 1}
            className={`absolute w-[268px] overflow-hidden rounded-2xl border border-white/20 bg-slate-950 text-white transition-all duration-700 ease-out sm:w-[296px] ${cardMotionClass(1)}`}
          >
            <div className="relative aspect-video w-full overflow-hidden bg-slate-900">
              <video
                ref={videoRef}
                src="/videos/hero-vlog-preview.mp4?v=2"
                poster="/images/hero-vlog-poster.jpg"
                muted
                playsInline
                preload="metadata"
                onEnded={(event) => {
                  if (progressBarRef.current) {
                    progressBarRef.current.style.transform = 'scaleX(1)';
                  }
                  setVideoSecond(VIDEO_TOTAL_SECONDS);
                  if (!isPaused) {
                    advanceSlide();
                  } else {
                    // 마우스를 올려 배너 순환을 멈춘 상태에서는 영상을 처음부터 자연스럽게 반복 재생합니다.
                    event.currentTarget.currentTime = 0;
                    event.currentTarget.play().catch(() => {});
                  }
                }}
                className="h-full w-full object-cover"
              />
              <div className="pointer-events-none absolute inset-0 bg-gradient-to-t from-black/60 via-transparent to-black/20" />

              <span className="absolute left-2.5 top-2.5 inline-flex items-center gap-1.5 rounded-full bg-black/65 px-2.5 py-0.5 text-[10px] font-semibold text-white backdrop-blur-sm">
                {activeIndex === 1 && !prefersReducedMotion ? (
                  <>
                    <span className="h-1.5 w-1.5 animate-pulse rounded-full bg-white" />
                    <span>재생 중</span>
                  </>
                ) : (
                  <>
                    <Film className="h-3 w-3 text-white" />
                    <span>동영상 포스트</span>
                  </>
                )}
              </span>

              {activeIndex !== 1 && (
                <div className="pointer-events-none absolute inset-0 flex items-center justify-center">
                  <span className="flex h-9 w-9 items-center justify-center rounded-full bg-black/55 text-white backdrop-blur-sm">
                    <Play className="ml-0.5 h-4 w-4 fill-current" />
                  </span>
                </div>
              )}

              <span className="absolute bottom-2 right-2.5 rounded bg-black/75 px-1.5 py-0.5 font-mono text-[10px] font-medium text-white">
                {formatShortTime(videoSecond)} / 0:06
              </span>

              <div className="absolute inset-x-0 bottom-0 h-0.5 overflow-hidden bg-white/25">
                <div
                  ref={progressBarRef}
                  className="h-full w-full origin-left bg-white will-change-transform"
                  style={{ transform: 'scaleX(0)' }}
                />
              </div>
            </div>

            <div className="flex items-center gap-2.5 px-3.5 py-3 sm:px-4">
              <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-indigo-500/30 text-xs font-bold text-indigo-100">
                온
              </div>
              <div className="min-w-0">
                <p className="truncate text-xs font-bold text-white sm:text-[13px]">
                  오후 다섯 시, 제주 해안길 산책과 커피 기록
                </p>
                <p className="truncate text-[11px] text-slate-400">계절의 온도 · 여행 브이로그</p>
              </div>
            </div>
          </div>

          {/* 카드 3: 1:1 커피챗 대화 카드 */}
          <div
            onClick={() => handleCardClick(2)}
            aria-hidden={activeIndex !== 2}
            className={`absolute w-[268px] overflow-hidden rounded-2xl border border-white/90 bg-white p-3.5 text-gray-900 transition-all duration-700 ease-out sm:w-[296px] sm:p-4 ${cardMotionClass(2)}`}
          >
            <div className="flex items-center justify-between border-b border-gray-100 pb-2.5">
              <div className="flex items-center gap-1.5">
                <span className="flex h-6 w-6 items-center justify-center rounded-lg bg-indigo-50 text-indigo-600">
                  <Coffee className="h-3.5 w-3.5" />
                </span>
                <span className="text-xs font-bold text-gray-900">1:1 커피챗</span>
              </div>
              <span className="rounded-full bg-indigo-50 px-2 py-0.5 text-[10px] font-semibold text-indigo-700">
                대화 진행 중
              </span>
            </div>

            <div className="mt-3 space-y-2.5 text-[11px] leading-relaxed">
              <div className="rounded-2xl rounded-tl-sm bg-gray-100 px-3 py-2 text-gray-700">
                <p className="mb-0.5 text-[10px] font-semibold text-gray-500">독자 지은님</p>
                <p className="break-keep">
                  작가님, 여행 에세이 잘 읽었습니다! 독립출판 준비 과정이 궁금해 대화 신청드려요.
                </p>
              </div>

              <div className="ml-4 rounded-2xl rounded-tr-sm bg-indigo-600 px-3 py-2 text-white">
                <p className="mb-0.5 text-[10px] font-medium text-indigo-200">작가 서연님</p>
                <p className="break-keep">
                  반갑습니다! 원고 정리부터 동네 서점 입고까지 편하게 이야기 나눠봐요 :)
                </p>
              </div>
            </div>

            <div className="mt-2.5 flex items-center justify-end gap-1 text-[10px] text-indigo-600">
              <CheckCheck className="h-3 w-3" />
              <span>실시간 읽음 · 블로그에서 바로 연결</span>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
