import type { Metadata } from 'next';
import Link from 'next/link';
import { ExternalLink, Flame, GitFork, Star } from 'lucide-react';
import { getGithubTrends } from '@/features/curation/api/trends';
import CurationDatePicker from '@/features/curation/components/CurationDatePicker';
import RankDeltaBadge from '@/features/curation/components/RankDeltaBadge';
import { PATHS } from '@/shared/constants/paths';

export const metadata: Metadata = {
  title: 'GitHub 트렌드',
  description:
    '매일 오전 7시(KST) 수집되는 GitHub 일간 인기 오픈소스와 한국어 AI 요약을 확인하세요.',
};

function buildTrendsHref(params: { date?: string | null; language?: string | null }): string {
  const qs = new URLSearchParams();
  if (params.date) qs.set('date', params.date);
  if (params.language) qs.set('language', params.language);
  const query = qs.toString();
  return query ? `${PATHS.TRENDS}?${query}` : PATHS.TRENDS;
}

export default async function GithubTrendsPage({
  searchParams,
}: {
  searchParams: Promise<{ date?: string; language?: string }>;
}) {
  const { date, language } = await searchParams;
  const trends = await getGithubTrends({ date, language, limit: 25 });
  const activeLanguage = language?.trim() || null;

  return (
    <div className="bg-gray-50/40 py-6 md:py-8">
      <div className="mx-auto max-w-6xl px-4 sm:px-6">
        <div className="mb-4 flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <div className="inline-flex items-center gap-1.5 text-xs font-semibold text-indigo-600">
              <Flame className="h-3.5 w-3.5" />
              <span>DAILY OPEN SOURCE CURATION</span>
            </div>
            <h1 className="mt-1 text-2xl font-extrabold tracking-tight text-gray-900">
              GitHub 트렌드
            </h1>
            <p className="mt-0.5 break-keep text-sm text-gray-500">
              매일 오전 7시(KST) 수집되는 일간 인기 오픈소스 Top 25를 한국어 요약과 함께 최근 30일간
              살펴볼 수 있습니다.
            </p>
          </div>

          <CurationDatePicker
            basePath={PATHS.TRENDS}
            availableDates={trends.availableDates}
            selectedDate={trends.trendDate}
            extraParams={{ language: activeLanguage }}
          />
        </div>

        {trends.languages.length > 0 && (
          <div className="mb-4 flex flex-wrap items-center gap-1.5">
            <Link
              href={buildTrendsHref({ date: trends.trendDate, language: null })}
              className={`rounded-full px-3 py-1 text-xs font-semibold transition-colors ${
                activeLanguage === null
                  ? 'bg-gray-900 text-white'
                  : 'border border-gray-200 bg-white text-gray-600 hover:border-gray-300 hover:text-gray-900'
              }`}
            >
              전체
            </Link>
            {trends.languages.map((lang) => {
              const isSelected = activeLanguage?.toLowerCase() === lang.toLowerCase();
              return (
                <Link
                  key={lang}
                  href={buildTrendsHref({ date: trends.trendDate, language: lang })}
                  className={`rounded-full px-3 py-1 text-xs font-medium transition-colors ${
                    isSelected
                      ? 'bg-indigo-600 text-white'
                      : 'border border-gray-200 bg-white text-gray-600 hover:border-indigo-200 hover:text-indigo-600'
                  }`}
                >
                  {lang}
                </Link>
              );
            })}
          </div>
        )}

        {trends.items.length === 0 ? (
          <div className="rounded-2xl border border-gray-200/80 bg-white px-6 py-16 text-center shadow-sm">
            <Flame className="mx-auto h-8 w-8 text-gray-300" />
            <p className="mt-3 text-sm font-semibold text-gray-800">
              아직 수집된 GitHub 트렌드 데이터가 없습니다
            </p>
            <p className="mt-1 text-xs text-gray-500">
              매일 오전 7시(KST) 배치 실행 후 일간 인기 저장소가 자동으로 표시됩니다.
            </p>
          </div>
        ) : (
          <ol className="divide-y divide-gray-100 overflow-hidden rounded-2xl border border-gray-200/80 bg-white shadow-sm">
            {trends.items.map((item) => {
              const isTop3 = item.rank <= 3;
              const summary = item.summaryKo || item.description;

              return (
                <li
                  key={item.repoFullName}
                  className="px-4 py-3.5 transition-colors hover:bg-gray-50/70 sm:px-5"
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
                        hasPreviousDate={trends.hasPreviousDate}
                      />
                    </div>

                    <div className="min-w-0 flex-1">
                      <div className="flex flex-wrap items-center justify-between gap-x-3 gap-y-1">
                        <div className="flex min-w-0 flex-wrap items-center gap-2">
                          <a
                            href={item.repoUrl}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="inline-flex items-center gap-1 break-all text-sm font-bold text-gray-900 transition-colors hover:text-indigo-600 sm:text-[15px]"
                          >
                            <span>{item.repoFullName}</span>
                            <ExternalLink className="h-3.5 w-3.5 shrink-0 text-gray-400" />
                          </a>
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
                        </div>
                      )}
                    </div>
                  </div>
                </li>
              );
            })}
          </ol>
        )}
      </div>
    </div>
  );
}
