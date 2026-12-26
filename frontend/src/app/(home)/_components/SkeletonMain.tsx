'use client';

import { useEffect, useState } from 'react';

const SKELETON_DELAY_MS = 200;

/**
 * 홈 화면(`/`) 레이아웃(상단 2열 큐레이션 + 하단 4열 블로그 피드)에 맞춘 로딩 스켈레톤입니다.
 * 200ms 미만 빠른 응답에서는 노출을 지연해 깜빡임(Flash of Loading State)을 방지합니다.
 */
const SkeletonMain = () => {
  const [visible, setVisible] = useState(false);

  useEffect(() => {
    const timer = window.setTimeout(() => setVisible(true), SKELETON_DELAY_MS);
    return () => window.clearTimeout(timer);
  }, []);

  return (
    <div
      aria-busy="true"
      className={`min-h-[70vh] bg-gray-50/40 py-8 transition-opacity duration-150 md:py-10 ${
        visible ? 'opacity-100' : 'opacity-0'
      }`}
    >
      <div className="mx-auto max-w-7xl px-4 sm:px-6">
        <div className="mb-10 sm:mb-12">
          <div className="mb-4 flex flex-col gap-3 border-b border-gray-200/80 pb-3.5 sm:mb-5 sm:flex-row sm:items-end sm:justify-between sm:pb-4">
            <div className="space-y-2">
              <div className="h-3.5 w-24 animate-pulse rounded bg-indigo-100" />
              <div className="h-7 w-40 animate-pulse rounded-md bg-gray-200" />
              <div className="h-4 w-72 max-w-full animate-pulse rounded-md bg-gray-100" />
            </div>
            <div className="h-5 w-36 animate-pulse rounded bg-gray-200" />
          </div>

          <div className="mb-4 h-10 w-80 max-w-full animate-pulse rounded-xl bg-gray-200/80" />

          <div className="grid grid-cols-1 gap-2.5 md:grid-cols-2">
            {Array.from({ length: 6 }).map((_, index) => (
              <div
                key={index}
                className="shadow-xs flex items-start gap-3 rounded-xl border border-gray-200/80 bg-white px-4 py-3"
              >
                <div className="mt-0.5 h-6 w-6 shrink-0 animate-pulse rounded-md bg-gray-200" />
                <div className="min-w-0 flex-1 space-y-2">
                  <div className="flex items-center justify-between gap-2">
                    <div className="h-4 w-2/3 animate-pulse rounded bg-gray-200" />
                    <div className="h-3.5 w-12 animate-pulse rounded bg-gray-100" />
                  </div>
                  <div className="h-3.5 w-full animate-pulse rounded bg-gray-100" />
                  <div className="h-4 w-16 animate-pulse rounded-full bg-gray-100" />
                </div>
              </div>
            ))}
          </div>
        </div>

        <div className="mb-6 flex flex-col gap-4 border-b border-gray-200/80 pb-4 sm:flex-row sm:items-end sm:justify-between">
          <div className="space-y-2">
            <div className="h-3.5 w-24 animate-pulse rounded bg-indigo-100" />
            <div className="h-7 w-44 animate-pulse rounded-md bg-gray-200" />
            <div className="h-4 w-64 animate-pulse rounded-md bg-gray-100" />
          </div>
          <div className="h-9 w-44 animate-pulse rounded-xl bg-gray-200" />
        </div>

        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 sm:gap-4 lg:grid-cols-3 xl:grid-cols-4">
          {Array.from({ length: 4 }).map((_, index) => (
            <div
              key={index}
              className="flex flex-row-reverse items-start gap-3.5 overflow-hidden rounded-2xl border border-gray-200/80 bg-white p-3.5 sm:flex-col sm:items-stretch sm:gap-0 sm:p-0"
            >
              <div className="mt-0.5 h-20 w-24 shrink-0 animate-pulse rounded-xl bg-gray-100 sm:mt-0 sm:aspect-video sm:h-auto sm:w-full sm:rounded-none" />
              <div className="min-w-0 flex-1 space-y-2.5 sm:space-y-3 sm:p-4">
                <div className="flex items-center gap-2">
                  <div className="h-4 w-4 animate-pulse rounded-full bg-gray-200 sm:h-6 sm:w-6" />
                  <div className="h-3.5 w-20 animate-pulse rounded bg-gray-200 sm:h-4 sm:w-24" />
                </div>
                <div className="h-4 w-4/5 animate-pulse rounded bg-gray-200 sm:h-5" />
                <div className="h-3.5 w-full animate-pulse rounded bg-gray-100 sm:h-4" />
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};

export default SkeletonMain;
