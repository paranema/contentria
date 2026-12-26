'use client';

import { useEffect, useState } from 'react';
import { CheckCircle2, ExternalLink, GitFork, Lightbulb, Sparkles, Star, X } from 'lucide-react';
import type { GithubTrendItem } from '../types';
import RankDeltaBadge from './RankDeltaBadge';

interface GithubTrendsListProps {
  items: GithubTrendItem[];
  hasPreviousDate?: boolean;
}

/**
 * GitHub 트렌드 컴팩트 리스트 및 상세 맥락(등장 배경·활용 대상) 팝업 모달 컴포넌트입니다.
 */
export default function GithubTrendsList({ items, hasPreviousDate }: GithubTrendsListProps) {
  const [selected, setSelected] = useState<GithubTrendItem | null>(null);

  useEffect(() => {
    if (!selected) return;

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setSelected(null);
      }
    };
    const originalOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    window.addEventListener('keydown', handleKeyDown);

    return () => {
      document.body.style.overflow = originalOverflow;
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, [selected]);

  return (
    <>
      <ol className="divide-y divide-gray-100 overflow-hidden rounded-2xl border border-gray-200/80 bg-white shadow-sm">
        {items.map((item) => {
          const isTop3 = item.rank <= 3;
          const summary = item.summaryKo || item.description;

          return (
            <li
              key={item.repoFullName}
              onClick={() => setSelected(item)}
              className="group cursor-pointer px-4 py-3.5 transition-colors hover:bg-indigo-50/30 sm:px-5"
            >
              <div className="flex items-start gap-3">
                <div className="mt-0.5 flex w-7 shrink-0 flex-col items-center gap-1">
                  <span
                    className={`flex h-6 w-6 items-center justify-center rounded-md text-xs font-bold tabular-nums ${
                      isTop3 ? 'bg-indigo-600 text-white' : 'bg-gray-100 text-gray-600'
                    }`}
                  >
                    {item.rank}
                  </span>
                  <RankDeltaBadge
                    rank={item.rank}
                    previousRank={item.previousRank}
                    hasPreviousDate={hasPreviousDate}
                  />
                </div>

                <div className="min-w-0 flex-1">
                  <div className="flex flex-wrap items-center justify-between gap-x-3 gap-y-1">
                    <div className="flex min-w-0 flex-wrap items-center gap-2">
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          setSelected(item);
                        }}
                        className="break-all text-left text-sm font-bold text-gray-900 transition-colors group-hover:text-indigo-600 sm:text-[15px]"
                      >
                        {item.repoFullName}
                      </button>
                      {item.language && (
                        <span className="rounded-full bg-slate-100 px-2 py-0.5 text-[11px] font-medium text-slate-700">
                          {item.language}
                        </span>
                      )}
                    </div>

                    <div className="flex shrink-0 items-center gap-3 text-xs tabular-nums text-gray-500">
                      <span className="inline-flex items-center gap-1 font-semibold text-amber-600">
                        <Star className="h-3.5 w-3.5 fill-amber-400 text-amber-500" />+
                        {item.starsToday.toLocaleString()} today
                      </span>
                      <span>★ {item.totalStars.toLocaleString()}</span>
                      <span className="hidden items-center gap-0.5 sm:inline-flex">
                        <GitFork className="h-3.5 w-3.5 text-gray-400" />
                        {item.forks.toLocaleString()}
                      </span>
                      <a
                        href={item.repoUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        onClick={(e) => e.stopPropagation()}
                        title="GitHub에서 바로 열기"
                        aria-label={`${item.repoFullName} GitHub 저장소 열기`}
                        className="inline-flex items-center rounded-md p-1 text-gray-400 transition-colors hover:bg-white hover:text-indigo-600"
                      >
                        <ExternalLink className="h-3.5 w-3.5" />
                      </a>
                    </div>
                  </div>

                  {summary && (
                    <p className="mt-1 break-keep text-[13px] leading-relaxed text-gray-600">
                      {summary}
                    </p>
                  )}

                  {item.tags.length > 0 && (
                    <div className="mt-2 flex flex-wrap items-center gap-1.5">
                      {item.tags.map((tag) => (
                        <span
                          key={tag}
                          className="rounded-md bg-indigo-50/70 px-2 py-0.5 text-[11px] font-medium text-indigo-700"
                        >
                          #{tag}
                        </span>
                      ))}
                      <span className="ml-auto hidden text-[11px] font-medium text-indigo-500 opacity-0 transition-opacity group-hover:opacity-100 sm:inline">
                        클릭해서 배경·활용처 보기
                      </span>
                    </div>
                  )}
                </div>
              </div>
            </li>
          );
        })}
      </ol>

      {selected && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="github-trend-modal-title"
          onClick={() => setSelected(null)}
          className="backdrop-blur-xs fixed inset-0 z-50 flex items-center justify-center bg-gray-900/50 p-4"
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="max-h-[85vh] w-full max-w-xl overflow-y-auto rounded-2xl border border-gray-200 bg-white shadow-2xl"
          >
            <div className="flex items-start justify-between gap-3 border-b border-gray-100 px-5 py-4">
              <div className="min-w-0">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="inline-flex h-6 min-w-6 items-center justify-center rounded-md bg-indigo-600 px-1.5 text-xs font-bold tabular-nums text-white">
                    #{selected.rank}
                  </span>
                  {selected.language && (
                    <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-semibold text-slate-700">
                      {selected.language}
                    </span>
                  )}
                  <span className="inline-flex items-center gap-1 text-xs font-semibold tabular-nums text-amber-600">
                    <Star className="h-3.5 w-3.5 fill-amber-400 text-amber-500" />+
                    {selected.starsToday.toLocaleString()} today
                  </span>
                  <span className="text-xs tabular-nums text-gray-500">
                    ★ {selected.totalStars.toLocaleString()}
                  </span>
                  <span className="inline-flex items-center gap-0.5 text-xs tabular-nums text-gray-500">
                    <GitFork className="h-3.5 w-3.5 text-gray-400" />
                    {selected.forks.toLocaleString()}
                  </span>
                </div>

                <h2
                  id="github-trend-modal-title"
                  className="mt-2 break-all text-lg font-extrabold text-gray-900"
                >
                  {selected.repoFullName}
                </h2>
              </div>

              <button
                type="button"
                onClick={() => setSelected(null)}
                aria-label="닫기"
                className="rounded-lg p-1.5 text-gray-400 transition-colors hover:bg-gray-100 hover:text-gray-700"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="space-y-4 px-5 py-5">
              {(selected.summaryKo || selected.description) && (
                <div>
                  <div className="flex items-center gap-1.5 text-xs font-bold text-indigo-600">
                    <Sparkles className="h-3.5 w-3.5" />
                    <span>핵심 요약</span>
                  </div>
                  <p className="mt-1.5 break-keep text-sm leading-relaxed text-gray-800">
                    {selected.summaryKo || selected.description}
                  </p>
                </div>
              )}

              <div className="rounded-xl border border-indigo-100/80 bg-indigo-50/40 p-4">
                <div className="flex items-center gap-1.5 text-xs font-bold text-indigo-700">
                  <Lightbulb className="h-3.5 w-3.5" />
                  <span>등장 배경 및 해결하는 문제</span>
                </div>
                {selected.backgroundKo ? (
                  <p className="mt-1.5 break-keep text-sm leading-relaxed text-gray-700">
                    {selected.backgroundKo}
                  </p>
                ) : (
                  <p className="mt-1.5 break-keep text-xs leading-relaxed text-gray-500">
                    이전 배치에서 수집된 항목이라 상세 배경 정보가 아직 생성되지 않았습니다. 다음
                    수집부터 자동으로 채워집니다.
                  </p>
                )}
              </div>

              {selected.useCases && selected.useCases.length > 0 && (
                <div>
                  <div className="flex items-center gap-1.5 text-xs font-bold text-gray-800">
                    <CheckCircle2 className="h-3.5 w-3.5 text-emerald-600" />
                    <span>주요 활용 대상 및 추천 사례</span>
                  </div>
                  <ul className="mt-2 space-y-1.5">
                    {selected.useCases.map((useCase) => (
                      <li
                        key={useCase}
                        className="flex items-start gap-2 break-keep text-sm leading-relaxed text-gray-700"
                      >
                        <span className="mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full bg-indigo-400" />
                        <span>{useCase}</span>
                      </li>
                    ))}
                  </ul>
                </div>
              )}

              {selected.description && (
                <div className="border-t border-gray-100 pt-3">
                  <p className="text-[11px] font-semibold text-gray-400">GitHub 원문 설명</p>
                  <p className="mt-1 text-xs leading-relaxed text-gray-500">
                    {selected.description}
                  </p>
                </div>
              )}

              {selected.tags.length > 0 && (
                <div className="flex flex-wrap items-center gap-1.5 pt-1">
                  {selected.tags.map((tag) => (
                    <span
                      key={tag}
                      className="rounded-md bg-indigo-50/70 px-2 py-0.5 text-xs font-medium text-indigo-700"
                    >
                      #{tag}
                    </span>
                  ))}
                </div>
              )}
            </div>

            <div className="flex items-center justify-end gap-2 border-t border-gray-100 bg-gray-50/70 px-5 py-3.5">
              <button
                type="button"
                onClick={() => setSelected(null)}
                className="rounded-lg border border-gray-200 bg-white px-3.5 py-2 text-xs font-semibold text-gray-600 transition-colors hover:bg-gray-100"
              >
                닫기
              </button>
              <a
                href={selected.repoUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 px-4 py-2 text-xs font-semibold text-white transition-colors hover:bg-indigo-700"
              >
                <span>GitHub 저장소 열기</span>
                <ExternalLink className="h-3.5 w-3.5" />
              </a>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
