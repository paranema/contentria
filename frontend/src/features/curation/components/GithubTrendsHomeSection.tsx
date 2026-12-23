import Link from 'next/link';
import { ArrowRight, ExternalLink, Flame, Star } from 'lucide-react';
import { PATHS } from '@/shared/constants/paths';
import { GithubTrendsPage } from '../types';
import RankDeltaBadge from './RankDeltaBadge';

interface GithubTrendsHomeSectionProps {
  page: GithubTrendsPage;
}

/**
 * 통합 홈 화면 상단에 노출하는 오늘의 GitHub 트렌드 Top 10 컴팩트 2열 랭킹 섹션입니다.
 * 수집된 데이터가 아직 없는 초기 상태에서는 섹션 자체를 숨겨 홈 레이아웃을 깔끔하게 유지합니다.
 */
export default function GithubTrendsHomeSection({ page }: GithubTrendsHomeSectionProps) {
  if (page.items.length === 0) {
    return null;
  }

  return (
    <section
      aria-label="오늘의 GitHub 트렌드"
      className="mb-10 rounded-2xl border border-gray-200/80 bg-white p-5 shadow-sm sm:p-6"
    >
      <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-indigo-50 text-indigo-600">
            <Flame className="h-4 w-4" />
          </span>
          <h2 className="text-base font-bold tracking-tight text-gray-900 sm:text-lg">
            오늘의 GitHub 트렌드
          </h2>
          {page.trendDate && (
            <span className="rounded-full bg-gray-100 px-2.5 py-0.5 text-[11px] font-medium tabular-nums text-gray-500">
              {page.trendDate}
            </span>
          )}
        </div>

        <Link
          href={PATHS.TRENDS}
          className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 transition-colors hover:text-indigo-700"
        >
          <span>전체 보기 (Top 25)</span>
          <ArrowRight className="h-3.5 w-3.5" />
        </Link>
      </div>

      <div className="grid grid-cols-1 gap-2.5 md:grid-cols-2">
        {page.items.map((item) => {
          const summary =
            item.summaryKo || item.description || '설명이 등록되지 않은 저장소입니다.';
          const isTop3 = item.rank <= 3;

          return (
            <a
              key={item.repoFullName}
              href={item.repoUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="group flex items-start gap-3 rounded-xl border border-gray-100 bg-gray-50/50 px-3.5 py-2.5 transition-colors hover:border-indigo-200 hover:bg-indigo-50/30"
            >
              <div className="mt-0.5 flex w-7 shrink-0 flex-col items-center gap-1">
                <span
                  className={`flex h-6 w-6 items-center justify-center rounded-md text-xs font-bold tabular-nums ${
                    isTop3
                      ? 'bg-indigo-600 text-white'
                      : 'bg-white text-gray-500 ring-1 ring-inset ring-gray-200'
                  }`}
                >
                  {item.rank}
                </span>
                <RankDeltaBadge
                  rank={item.rank}
                  previousRank={item.previousRank}
                  hasPreviousDate={page.hasPreviousDate}
                />
              </div>

              <div className="min-w-0 flex-1">
                <div className="flex items-center justify-between gap-2">
                  <span className="truncate text-sm font-semibold text-gray-900 transition-colors group-hover:text-indigo-600">
                    {item.repoFullName}
                  </span>
                  <span className="inline-flex shrink-0 items-center gap-1 text-[11px] font-semibold tabular-nums text-amber-600">
                    <Star className="h-3 w-3 fill-amber-400 text-amber-500" />+
                    {item.starsToday.toLocaleString()}
                  </span>
                </div>

                <p className="mt-0.5 line-clamp-1 break-keep text-xs text-gray-600">{summary}</p>

                <div className="mt-1 flex items-center gap-2 text-[11px] text-gray-400">
                  {item.language && (
                    <span className="font-medium text-gray-500">{item.language}</span>
                  )}
                  <span className="tabular-nums">★ {item.totalStars.toLocaleString()}</span>
                  <ExternalLink className="ml-auto h-3 w-3 opacity-0 transition-opacity group-hover:opacity-100" />
                </div>
              </div>
            </a>
          );
        })}
      </div>
    </section>
  );
}
