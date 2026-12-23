import type { Metadata } from 'next';
import Link from 'next/link';
import { Calendar, ExternalLink, Flame, GitFork, SquarePen, Star } from 'lucide-react';
import { getGithubTrends } from '@/features/curation/api/trends';
import RankDeltaBadge from '@/features/curation/components/RankDeltaBadge';
import { getMyProfileOrNull } from '@/features/member/api/profile';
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
  const [trends, user] = await Promise.all([
    getGithubTrends({ date, language, limit: 25 }),
    getMyProfileOrNull(),
  ]);

  const activeLanguage = language?.trim() || null;

  return (
    <div className="bg-gray-50/40 py-8 md:py-10">
      <div className="mx-auto max-w-5xl px-6">
        <div className="mb-6 flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <div className="inline-flex items-center gap-2 text-xs font-semibold text-indigo-600">
              <Flame className="h-4 w-4" />
              <span>DAILY OPEN SOURCE CURATION</span>
            </div>
            <h1 className="mt-1 text-2xl font-extrabold tracking-tight text-gray-900 sm:text-3xl">
              GitHub 트렌드
            </h1>
            <p className="mt-1 break-keep text-sm text-gray-500">
              매일 오전 7시(KST) 수집되는 일간 인기 오픈소스 Top 25를 한국어 요약과 함께 최근 30일간
              살펴볼 수 있습니다.
            </p>
          </div>

          {trends.availableDates.length > 0 && (
            <div className="flex flex-wrap items-center gap-1.5">
              <span className="mr-1 inline-flex items-center gap-1 text-xs font-medium text-gray-500">
                <Calendar className="h-3.5 w-3.5" />
                날짜
              </span>
              {trends.availableDates.slice(0, 7).map((d) => {
                const isSelected = d === trends.trendDate;
                return (
                  <Link
                    key={d}
                    href={buildTrendsHref({ date: d, language: activeLanguage })}
                    className={`rounded-lg px-2.5 py-1 text-xs font-medium tabular-nums transition-colors ${
                      isSelected
                        ? 'bg-indigo-600 text-white shadow-sm'
                        : 'border border-gray-200 bg-white text-gray-600 hover:border-indigo-200 hover:text-indigo-600'
                    }`}
                  >
                    {d.slice(5)}
                  </Link>
                );
              })}
            </div>
          )}
        </div>

        {trends.languages.length > 0 && (
          <div className="mb-6 flex flex-wrap items-center gap-1.5">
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
          <ol className="space-y-3">
            {trends.items.map((item) => {
              const isTop3 = item.rank <= 3;
              return (
                <li
                  key={item.repoFullName}
                  className="rounded-2xl border border-gray-200/80 bg-white p-5 shadow-sm transition-colors hover:border-indigo-200"
                >
                  <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                    <div className="flex min-w-0 items-start gap-3.5">
                      <div className="mt-0.5 flex w-8 shrink-0 flex-col items-center gap-1.5">
                        <span
                          className={`flex h-7 w-7 items-center justify-center rounded-lg text-xs font-bold tabular-nums ${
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
                        <div className="flex flex-wrap items-center gap-2">
                          <a
                            href={item.repoUrl}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="break-all text-base font-bold text-gray-900 transition-colors hover:text-indigo-600"
                          >
                            {item.repoFullName}
                          </a>
                          {item.language && (
                            <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-medium text-slate-700">
                              {item.language}
                            </span>
                          )}
                        </div>

                        {item.summaryKo ? (
                          <p className="mt-2 break-keep text-sm leading-relaxed text-gray-700">
                            {item.summaryKo}
                          </p>
                        ) : item.description ? (
                          <p className="mt-2 break-keep text-sm leading-relaxed text-gray-600">
                            {item.description}
                          </p>
                        ) : null}

                        {item.summaryKo && item.description && (
                          <p className="mt-1.5 text-xs text-gray-400">{item.description}</p>
                        )}

                        {item.tags.length > 0 && (
                          <div className="mt-2.5 flex flex-wrap items-center gap-1.5">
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

                    <div className="flex shrink-0 flex-wrap items-center gap-2 sm:flex-col sm:items-end">
                      <div className="flex items-center gap-3 text-xs tabular-nums text-gray-500">
                        <span className="inline-flex items-center gap-1 font-semibold text-amber-600">
                          <Star className="h-3.5 w-3.5 fill-amber-400 text-amber-500" />+
                          {item.starsToday.toLocaleString()} today
                        </span>
                        <span>★ {item.totalStars.toLocaleString()}</span>
                        <span className="inline-flex items-center gap-0.5">
                          <GitFork className="h-3.5 w-3.5 text-gray-400" />
                          {item.forks.toLocaleString()}
                        </span>
                      </div>

                      <div className="flex items-center gap-2">
                        <a
                          href={item.repoUrl}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="inline-flex items-center gap-1 rounded-lg border border-gray-200 bg-white px-2.5 py-1.5 text-xs font-semibold text-gray-700 transition-colors hover:border-indigo-200 hover:text-indigo-600"
                        >
                          <span>GitHub</span>
                          <ExternalLink className="h-3.5 w-3.5" />
                        </a>
                        {user && (
                          <Link
                            href="/dashboard/posts/new"
                            className="inline-flex items-center gap-1 rounded-lg bg-indigo-50 px-2.5 py-1.5 text-xs font-semibold text-indigo-700 transition-colors hover:bg-indigo-100"
                          >
                            <SquarePen className="h-3.5 w-3.5" />
                            <span>글 쓰기</span>
                          </Link>
                        )}
                      </div>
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
