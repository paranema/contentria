import type { Metadata } from 'next';
import Link from 'next/link';
import { ArrowUp, Calendar, ExternalLink, MessageSquare, Newspaper, SquarePen } from 'lucide-react';
import { getHackerNews } from '@/features/curation/api/news';
import RankDeltaBadge from '@/features/curation/components/RankDeltaBadge';
import { getMyProfileOrNull } from '@/features/member/api/profile';
import { PATHS } from '@/shared/constants/paths';

export const metadata: Metadata = {
  title: '개발 뉴스',
  description:
    '매일 오전 7시 10분(KST) Hacker News에서 수집되는 일간 인기 개발 뉴스와 한국어 AI 요약을 확인하세요.',
};

function buildNewsHref(params: { date?: string | null; category?: string | null }): string {
  const qs = new URLSearchParams();
  if (params.date) qs.set('date', params.date);
  if (params.category) qs.set('category', params.category);
  const query = qs.toString();
  return query ? `${PATHS.NEWS}?${query}` : PATHS.NEWS;
}

export default async function DevNewsPage({
  searchParams,
}: {
  searchParams: Promise<{ date?: string; category?: string }>;
}) {
  const { date, category } = await searchParams;
  const [news, user] = await Promise.all([
    getHackerNews({ date, category, limit: 20 }),
    getMyProfileOrNull(),
  ]);

  const activeCategory = category?.trim() || null;

  return (
    <div className="bg-gray-50/40 py-8 md:py-10">
      <div className="mx-auto max-w-5xl px-4 sm:px-6">
        <div className="mb-6 flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <div className="inline-flex items-center gap-2 text-xs font-semibold text-indigo-600">
              <Newspaper className="h-4 w-4" />
              <span>DAILY HACKER NEWS CURATION</span>
            </div>
            <h1 className="mt-1 text-2xl font-extrabold tracking-tight text-gray-900 sm:text-3xl">
              개발 뉴스
            </h1>
            <p className="mt-1 break-keep text-sm text-gray-500">
              매일 오전 7시 10분(KST) Hacker News 공식 API에서 수집되는 글로벌 개발 화제 글 Top 20을
              한국어 요약과 함께 최근 30일간 살펴볼 수 있습니다.
            </p>
          </div>

          {news.availableDates.length > 0 && (
            <div className="flex flex-wrap items-center gap-1.5">
              <span className="mr-1 inline-flex items-center gap-1 text-xs font-medium text-gray-500">
                <Calendar className="h-3.5 w-3.5" />
                날짜
              </span>
              {news.availableDates.slice(0, 7).map((d) => {
                const isSelected = d === news.trendDate;
                return (
                  <Link
                    key={d}
                    href={buildNewsHref({ date: d, category: activeCategory })}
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

        {news.categories.length > 0 && (
          <div className="mb-6 flex flex-wrap items-center gap-1.5">
            <Link
              href={buildNewsHref({ date: news.trendDate, category: null })}
              className={`rounded-full px-3 py-1 text-xs font-semibold transition-colors ${
                activeCategory === null
                  ? 'bg-gray-900 text-white'
                  : 'border border-gray-200 bg-white text-gray-600 hover:border-gray-300 hover:text-gray-900'
              }`}
            >
              전체
            </Link>
            {news.categories.map((cat) => {
              const isSelected = activeCategory?.toLowerCase() === cat.toLowerCase();
              return (
                <Link
                  key={cat}
                  href={buildNewsHref({ date: news.trendDate, category: cat })}
                  className={`rounded-full px-3 py-1 text-xs font-medium transition-colors ${
                    isSelected
                      ? 'bg-indigo-600 text-white'
                      : 'border border-gray-200 bg-white text-gray-600 hover:border-indigo-200 hover:text-indigo-600'
                  }`}
                >
                  {cat}
                </Link>
              );
            })}
          </div>
        )}

        {news.items.length === 0 ? (
          <div className="rounded-2xl border border-gray-200/80 bg-white px-6 py-16 text-center shadow-sm">
            <Newspaper className="mx-auto h-8 w-8 text-gray-300" />
            <p className="mt-3 text-sm font-semibold text-gray-800">
              아직 수집된 개발 뉴스 데이터가 없습니다
            </p>
            <p className="mt-1 text-xs text-gray-500">
              매일 오전 7시 10분(KST) 배치 실행 후 Hacker News 일간 주요 뉴스가 자동으로 표시됩니다.
            </p>
          </div>
        ) : (
          <ol className="space-y-3">
            {news.items.map((item) => {
              const isTop3 = item.rank <= 3;
              const headline = item.titleKo || item.titleEn;

              return (
                <li
                  key={item.hnItemId}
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
                          hasPreviousDate={news.hasPreviousDate}
                        />
                      </div>

                      <div className="min-w-0 flex-1">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="rounded-full bg-indigo-50 px-2.5 py-0.5 text-[11px] font-semibold text-indigo-700">
                            {item.category}
                          </span>
                          <span className="text-xs font-medium text-gray-400">
                            {item.sourceDomain}
                          </span>
                        </div>

                        <a
                          href={item.articleUrl}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="mt-1.5 block break-keep text-base font-bold leading-snug text-gray-900 transition-colors hover:text-indigo-600"
                        >
                          {headline}
                        </a>

                        {item.titleKo && (
                          <p className="mt-0.5 break-words text-xs text-gray-400">{item.titleEn}</p>
                        )}

                        {item.summaryKo && (
                          <p className="mt-2 break-keep text-sm leading-relaxed text-gray-700">
                            {item.summaryKo}
                          </p>
                        )}

                        {item.tags.length > 0 && (
                          <div className="mt-2.5 flex flex-wrap items-center gap-1.5">
                            {item.tags.map((tag) => (
                              <span
                                key={tag}
                                className="rounded-md bg-slate-100/80 px-2 py-0.5 text-[11px] font-medium text-slate-700"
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
                        <span className="inline-flex items-center gap-0.5 font-semibold text-amber-600">
                          <ArrowUp className="h-3.5 w-3.5" />
                          {item.score.toLocaleString()}
                        </span>
                        <a
                          href={item.hnUrl}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="inline-flex items-center gap-1 text-gray-500 transition-colors hover:text-indigo-600"
                          title="Hacker News 토론 보기"
                        >
                          <MessageSquare className="h-3.5 w-3.5" />
                          <span>{item.commentCount.toLocaleString()}</span>
                        </a>
                      </div>

                      <div className="flex items-center gap-2">
                        <a
                          href={item.articleUrl}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="inline-flex items-center gap-1 rounded-lg border border-gray-200 bg-white px-2.5 py-1.5 text-xs font-semibold text-gray-700 transition-colors hover:border-indigo-200 hover:text-indigo-600"
                        >
                          <span>원문</span>
                          <ExternalLink className="h-3.5 w-3.5" />
                        </a>
                        <a
                          href={item.hnUrl}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="inline-flex items-center gap-1 rounded-lg border border-gray-200 bg-white px-2.5 py-1.5 text-xs font-medium text-gray-600 transition-colors hover:border-indigo-200 hover:text-indigo-600"
                        >
                          <span>HN 토론</span>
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
