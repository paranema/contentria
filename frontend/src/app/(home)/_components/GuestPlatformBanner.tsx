'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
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
      '독서 노트, 기술 정리, 취향 기록까지 주제별 블로그에 담아 나만의 이야기를 쌓아갈 수 있습니다.',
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
    durationMs: 6000,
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
const WAVE_BAR_HEIGHTS = [38, 68, 52, 92, 60, 100, 76, 48, 86, 62, 74, 42];
const VIDEO_CAPTIONS = [
  '오후 다섯 시, 창밖 빛이 가장 좋은 시간',
  '글만으로는 다 담기지 않는 현장의 분위기',
  'HLS 스트리밍으로 끊김 없이 함께 전합니다',
];

function formatShortTime(seconds: number): string {
  const clamped = Math.max(0, Math.min(VIDEO_TOTAL_SECONDS, Math.floor(seconds)));
  return `0:0${clamped}`;
}

/**
 * 비로그인 방문자에게 글·동영상·1:1 커피챗의 3가지 핵심 경험을 시그니처 인디고 톤과 입체 UI 카드 순환으로 보여주는 상단 히어로 배너입니다.
 */
export default function GuestPlatformBanner() {
  const [activeIndex, setActiveIndex] = useState(0);
  const [isPaused, setIsPaused] = useState(false);
  const [prefersReducedMotion, setPrefersReducedMotion] = useState(false);
  const [videoSecond, setVideoSecond] = useState(0);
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

  // 동영상 카드가 전면(index 1)에 오면 6초 주기로 진행 바와 타임코드를 부드럽게 갱신합니다.
  useEffect(() => {
    const setBarScale = (ratio: number) => {
      if (progressBarRef.current) {
        progressBarRef.current.style.transform = `scaleX(${ratio})`;
      }
    };

    if (activeIndex !== 1 || prefersReducedMotion) {
      setBarScale(0);
      setVideoSecond(0);
      return;
    }

    const durationMs = VIDEO_TOTAL_SECONDS * 1000;
    const startedAt = performance.now();
    let rafId = 0;

    const tick = (now: number) => {
      const elapsed = (now - startedAt) % durationMs;
      const ratio = Math.min(1, Math.max(0, elapsed / durationMs));
      setBarScale(ratio);

      const sec = Math.min(VIDEO_TOTAL_SECONDS, Math.floor(elapsed / 1000));
      setVideoSecond((prev) => (prev === sec ? prev : sec));

      rafId = window.requestAnimationFrame(tick);
    };

    rafId = window.requestAnimationFrame(tick);
    return () => window.cancelAnimationFrame(rafId);
  }, [activeIndex, prefersReducedMotion]);

  // 활성 슬라이드 유지 시간마다 다음 카드로 자동 순환합니다.
  useEffect(() => {
    if (isPaused || prefersReducedMotion) return;
    const currentSlide = HERO_SLIDES[activeIndex];
    const timer = window.setTimeout(advanceSlide, currentSlide.durationMs);
    return () => window.clearTimeout(timer);
  }, [activeIndex, isPaused, prefersReducedMotion, advanceSlide]);

  const activeSlide = HERO_SLIDES[activeIndex];
  const isVideoPlaying = activeIndex === 1 && !prefersReducedMotion;
  const currentCaption = VIDEO_CAPTIONS[Math.floor(videoSecond / 2) % VIDEO_CAPTIONS.length];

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

          <h1 className="mt-4 min-h-[4.25rem] break-keep text-2xl font-semibold leading-[1.32] tracking-tight text-indigo-100/75 sm:min-h-[4.75rem] sm:text-[1.75rem] lg:text-[1.9rem]">
            {activeSlide.leadBefore}
            <span className="font-extrabold text-white">{activeSlide.leadHighlight}</span>
            {activeSlide.leadAfter}
          </h1>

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

        {/* 우측: 3단 입체 순환 UI 카드 스택 */}
        <div className="relative mx-auto flex h-[250px] w-full max-w-[390px] items-center justify-center sm:h-[270px]">
          {/* 카드 1: 글과 기록 (마크다운·에세이 UI 카드) */}
          <div
            onClick={() => handleCardClick(0)}
            aria-hidden={activeIndex !== 0}
            className={`absolute w-[268px] overflow-hidden rounded-2xl border border-white/90 bg-white p-3.5 text-gray-900 transition-all duration-700 ease-out sm:w-[296px] sm:p-4 ${cardMotionClass(0)}`}
          >
            <div className="flex items-center justify-between border-b border-gray-100 pb-2.5">
              <div className="flex items-center gap-1.5">
                <span className="flex h-6 w-6 items-center justify-center rounded-lg bg-indigo-50 text-indigo-600">
                  <BookOpen className="h-3.5 w-3.5" />
                </span>
                <span className="text-xs font-bold text-gray-900">글과 기록</span>
              </div>
              <span className="rounded-full bg-indigo-50 px-2 py-0.5 text-[10px] font-semibold text-indigo-700">
                독서 · 에세이
              </span>
            </div>

            <div className="mt-3">
              <p className="line-clamp-1 text-xs font-bold tracking-tight text-gray-900 sm:text-[13px]">
                천천히 읽고 오래 남기는 기록의 힘
              </p>

              <p className="mt-2 rounded-r-lg border-l-2 border-indigo-500 bg-slate-50/90 px-2.5 py-2 text-[11px] leading-relaxed text-gray-600">
                밑줄 그은 문장 하나가 계절을 건너 다시 나를 붙잡아 줄 때가 있습니다.
              </p>

              <p className="mt-2 line-clamp-1 text-[11px] text-gray-500">
                핵심 생각은{' '}
                <code className="rounded border border-slate-200 bg-slate-100 px-1.5 py-0.5 font-mono text-[10px] font-medium text-slate-700">
                  기록
                </code>{' '}
                태그로 모아 정리합니다.
              </p>
            </div>

            <div className="mt-3 flex items-center justify-between border-t border-gray-100 pt-2.5 text-[10px] text-gray-400">
              <span>일요일 아침의 서재 · 3분 읽기</span>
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

          {/* 카드 2: 동영상 포스트 (HLS 스트리밍 플레이어 UI 카드) */}
          <div
            onClick={() => handleCardClick(1)}
            aria-hidden={activeIndex !== 1}
            className={`absolute w-[268px] overflow-hidden rounded-2xl border border-white/20 bg-slate-950 text-white transition-all duration-700 ease-out sm:w-[296px] ${cardMotionClass(1)}`}
          >
            <div className="relative aspect-video w-full overflow-hidden bg-gradient-to-br from-slate-900 via-indigo-950 to-slate-900">
              {/* 은은한 인디고 광원 및 격자 배경 */}
              <div
                aria-hidden="true"
                className={`pointer-events-none absolute -right-8 -top-8 h-32 w-32 rounded-full bg-indigo-500/30 blur-2xl ${
                  isVideoPlaying ? 'animate-pulse' : ''
                }`}
              />
              <div
                aria-hidden="true"
                className="pointer-events-none absolute -bottom-10 -left-6 h-28 w-28 rounded-full bg-sky-400/20 blur-2xl"
              />

              <span className="absolute left-2.5 top-2.5 inline-flex items-center gap-1.5 rounded-full bg-white/10 px-2.5 py-0.5 text-[10px] font-semibold text-white backdrop-blur-sm">
                {isVideoPlaying ? (
                  <>
                    <span className="h-1.5 w-1.5 animate-pulse rounded-full bg-indigo-300" />
                    <span>재생 중 · HLS</span>
                  </>
                ) : (
                  <>
                    <Film className="h-3 w-3 text-indigo-200" />
                    <span>동영상 포스트</span>
                  </>
                )}
              </span>

              {/* 중앙 파형 모션 또는 재생 아이콘 */}
              <div className="relative flex h-full flex-col items-center justify-center px-5 pb-3 pt-4">
                {isVideoPlaying ? (
                  <>
                    <div aria-hidden="true" className="flex h-10 items-center gap-1.5">
                      {WAVE_BAR_HEIGHTS.map((height, index) => (
                        <span
                          key={index}
                          className="hero-wave-bar w-1 rounded-full bg-gradient-to-t from-indigo-400 to-white/95"
                          style={{
                            height: `${height}%`,
                            animationDelay: `${index * 90}ms`,
                          }}
                        />
                      ))}
                    </div>
                    <p className="mt-2.5 max-w-full truncate rounded-full border border-white/10 bg-black/35 px-3 py-1 text-[10px] font-medium text-indigo-100/95 backdrop-blur-sm">
                      {currentCaption}
                    </p>
                  </>
                ) : (
                  <span className="flex h-10 w-10 items-center justify-center rounded-full border border-white/20 bg-white/10 text-white backdrop-blur-sm">
                    <Play className="ml-0.5 h-4 w-4 fill-current" />
                  </span>
                )}
              </div>

              <span className="absolute bottom-2 right-2.5 rounded bg-black/60 px-1.5 py-0.5 font-mono text-[10px] font-medium text-indigo-100">
                {formatShortTime(videoSecond)} / 0:06
              </span>

              <div className="absolute inset-x-0 bottom-0 h-0.5 overflow-hidden bg-white/20">
                <div
                  ref={progressBarRef}
                  className="h-full w-full origin-left bg-indigo-300 will-change-transform"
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
                <p className="truncate text-[11px] text-slate-400">계절의 온도 · HLS 스트리밍</p>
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
