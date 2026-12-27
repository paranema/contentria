'use client';

import { useEffect, useState } from 'react';

const SKELETON_DELAY_MS = 200;

interface CurationPageSkeletonProps {
  variant: 'list' | 'grid';
}

/**
 * 큐레이션 전용 페이지(`/trends`, `/news`, `/briefing`, `/bills`)의 실제 레이아웃에 맞춘 로딩 스켈레톤입니다.
 * 200ms 미만 빠른 전환에서는 노출을 지연해 깜빡임을 방지합니다.
 */
export default function CurationPageSkeleton({ variant }: CurationPageSkeletonProps) {
  const [visible, setVisible] = useState(false);

  useEffect(() => {
    const timer = window.setTimeout(() => setVisible(true), SKELETON_DELAY_MS);
    return () => window.clearTimeout(timer);
  }, []);

  return (
    <div
      aria-busy="true"
      className={`min-h-[70vh] bg-gray-50/40 py-6 transition-opacity duration-150 md:py-8 ${
        visible ? 'opacity-100' : 'opacity-0'
      }`}
    >
      <div className="mx-auto max-w-7xl px-4 sm:px-6">
        <div className="mb-4 flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
          <div className="space-y-2">
            <div className="h-3.5 w-36 animate-pulse rounded bg-indigo-100" />
            <div className="h-7 w-40 animate-pulse rounded-md bg-gray-200" />
            <div className="h-4 w-72 max-w-full animate-pulse rounded-md bg-gray-100 sm:w-96" />
          </div>
          <div className="h-9 w-44 shrink-0 animate-pulse rounded-xl bg-gray-200" />
        </div>

        <div className="mb-4 flex flex-wrap items-center gap-1.5">
          {Array.from({ length: 6 }).map((_, index) => (
            <div key={index} className="h-7 w-14 animate-pulse rounded-full bg-gray-200/80" />
          ))}
        </div>

        {variant === 'list' ? (
          <div className="divide-y divide-gray-100 overflow-hidden rounded-2xl border border-gray-200/80 bg-white shadow-sm">
            {Array.from({ length: 8 }).map((_, index) => (
              <div key={index} className="px-4 py-3.5 sm:px-5">
                <div className="flex items-start gap-3">
                  <div className="mt-0.5 flex w-7 shrink-0 flex-col items-center gap-1.5">
                    <div className="h-6 w-6 animate-pulse rounded-md bg-gray-200" />
                    <div className="h-3 w-6 animate-pulse rounded bg-gray-100" />
                  </div>
                  <div className="min-w-0 flex-1 space-y-2">
                    <div className="flex items-center justify-between gap-3">
                      <div className="flex items-center gap-2">
                        <div className="h-4 w-44 animate-pulse rounded bg-gray-200 sm:w-60" />
                        <div className="h-4 w-14 animate-pulse rounded-full bg-gray-100" />
                      </div>
                      <div className="hidden h-4 w-32 animate-pulse rounded bg-gray-100 sm:block" />
                    </div>
                    <div className="h-3.5 w-full animate-pulse rounded bg-gray-100" />
                    <div className="flex items-center gap-1.5 pt-0.5">
                      <div className="h-4 w-12 animate-pulse rounded bg-gray-100" />
                      <div className="h-4 w-14 animate-pulse rounded bg-gray-100" />
                      <div className="h-4 w-12 animate-pulse rounded bg-gray-100" />
                    </div>
                  </div>
                </div>
              </div>
            ))}
          </div>
        ) : (
          <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
            {Array.from({ length: 8 }).map((_, index) => (
              <div
                key={index}
                className="flex flex-col rounded-2xl border border-gray-200/80 bg-white p-4 shadow-sm"
              >
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-1.5">
                    <div className="h-5 w-12 animate-pulse rounded-full bg-indigo-100/80" />
                    <div className="h-5 w-16 animate-pulse rounded-full bg-gray-100" />
                  </div>
                  <div className="h-4 w-10 animate-pulse rounded bg-gray-100" />
                </div>
                <div className="mt-2.5 h-5 w-4/5 animate-pulse rounded bg-gray-200" />
                <div className="mt-2 space-y-1.5">
                  <div className="h-3.5 w-full animate-pulse rounded bg-gray-100" />
                  <div className="h-3.5 w-11/12 animate-pulse rounded bg-gray-100" />
                </div>
                <div className="mt-3 flex items-center gap-1.5">
                  <div className="h-4 w-14 animate-pulse rounded bg-gray-100" />
                  <div className="h-4 w-16 animate-pulse rounded bg-gray-100" />
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
