import type { Metadata } from 'next';
import Link from 'next/link';
import { Calendar, ExternalLink, Landmark, SquarePen } from 'lucide-react';
import { getPolicyNews } from '@/features/curation/api/policyNews';
import { getMyProfileOrNull } from '@/features/member/api/profile';
import { PATHS } from '@/shared/constants/paths';

export const metadata: Metadata = {
  title: '정책 브리핑',
  description:
    '매일 오전 7시 20분(KST) 대한민국 정책브리핑 공식 OpenAPI에서 수집되는 정부 정책 발표와 핵심 요약을 확인하세요.',
};

function buildBriefingHref(params: { date?: string | null; category?: string | null }): string {
  const qs = new URLSearchParams();
  if (params.date) qs.set('date', params.date);
  if (params.category) qs.set('category', params.category);
  const query = qs.toString();
  return query ? `${PATHS.BRIEFING}?${query}` : PATHS.BRIEFING;
}

export default async function PolicyBriefingPage({
  searchParams,
}: {
  searchParams: Promise<{ date?: string; category?: string }>;
}) {
  const { date, category } = await searchParams;
  const [policyNews, user] = await Promise.all([
    getPolicyNews({ date, category, limit: 20 }),
    getMyProfileOrNull(),
  ]);

  const activeCategory = category?.trim() || null;

  return (
    <div className="bg-gray-50/40 py-8 md:py-10">
      <div className="mx-auto max-w-5xl px-4 sm:px-6">
        <div className="mb-6 flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <div className="inline-flex items-center gap-2 text-xs font-semibold text-indigo-600">
              <Landmark className="h-4 w-4" />
              <span>DAILY POLICY BRIEFING</span>
            </div>
            <h1 className="mt-1 text-2xl font-extrabold tracking-tight text-gray-900 sm:text-3xl">
              정책 브리핑
            </h1>
            <p className="mt-1 break-keep text-sm text-gray-500">
              매일 오전 7시 20분(KST) 대한민국 정책브리핑(공공누리 제1유형) 공식 API에서 수집한
              부처별 정책 발표를 중립적 핵심 요약과 함께 최근 30일간 제공합니다.
            </p>
          </div>

          {policyNews.availableDates.length > 0 && (
            <div className="flex flex-wrap items-center gap-1.5">
              <span className="mr-1 inline-flex items-center gap-1 text-xs font-medium text-gray-500">
                <Calendar className="h-3.5 w-3.5" />
                날짜
              </span>
              {policyNews.availableDates.slice(0, 7).map((d) => {
                const isSelected = d === policyNews.trendDate;
                return (
                  <Link
                    key={d}
                    href={buildBriefingHref({ date: d, category: activeCategory })}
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

        {policyNews.categories.length > 0 && (
          <div className="mb-6 flex flex-wrap items-center gap-1.5">
            <Link
              href={buildBriefingHref({ date: policyNews.trendDate, category: null })}
              className={`rounded-full px-3 py-1 text-xs font-semibold transition-colors ${
                activeCategory === null
                  ? 'bg-gray-900 text-white'
                  : 'border border-gray-200 bg-white text-gray-600 hover:border-gray-300 hover:text-gray-900'
              }`}
            >
              전체
            </Link>
            {policyNews.categories.map((cat) => {
              const isSelected = activeCategory?.toLowerCase() === cat.toLowerCase();
              return (
                <Link
                  key={cat}
                  href={buildBriefingHref({ date: policyNews.trendDate, category: cat })}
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

        {policyNews.items.length === 0 ? (
          <div className="rounded-2xl border border-gray-200/80 bg-white px-6 py-16 text-center shadow-sm">
            <Landmark className="mx-auto h-8 w-8 text-gray-300" />
            <p className="mt-3 text-sm font-semibold text-gray-800">
              아직 수집된 정책 브리핑 데이터가 없습니다
            </p>
            <p className="mt-1 text-xs text-gray-500">
              매일 오전 7시 20분(KST) 배치 실행 후 정부 정책 발표 요약이 자동으로 표시됩니다.
            </p>
          </div>
        ) : (
          <ol className="space-y-3">
            {policyNews.items.map((item) => {
              const isTop3 = item.rank <= 3;

              return (
                <li
                  key={item.newsId}
                  className="rounded-2xl border border-gray-200/80 bg-white p-5 shadow-sm transition-colors hover:border-indigo-200"
                >
                  <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                    <div className="flex min-w-0 items-start gap-3.5">
                      <span
                        className={`mt-0.5 flex h-7 w-7 shrink-0 items-center justify-center rounded-lg text-xs font-bold tabular-nums ${
                          isTop3 ? 'bg-indigo-600 text-white' : 'bg-gray-100 text-gray-600'
                        }`}
                      >
                        {item.rank}
                      </span>

                      <div className="min-w-0 flex-1">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="rounded-full bg-indigo-50 px-2.5 py-0.5 text-[11px] font-semibold text-indigo-700">
                            {item.category}
                          </span>
                          <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-medium text-slate-700">
                            {item.ministry}
                          </span>
                        </div>

                        <a
                          href={item.articleUrl}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="mt-1.5 block break-keep text-base font-bold leading-snug text-gray-900 transition-colors hover:text-indigo-600"
                        >
                          {item.title}
                        </a>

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

                    <div className="flex shrink-0 items-center gap-2 sm:flex-col sm:items-end">
                      <a
                        href={item.articleUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="inline-flex items-center gap-1 rounded-lg border border-gray-200 bg-white px-2.5 py-1.5 text-xs font-semibold text-gray-700 transition-colors hover:border-indigo-200 hover:text-indigo-600"
                      >
                        <span>정책브리핑 원문</span>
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
                </li>
              );
            })}
          </ol>
        )}

        <p className="mt-6 text-center text-xs text-gray-400">
          출처: 문화체육관광부 대한민국 정책브리핑(korea.kr) 공공데이터포털 OpenAPI · 공공누리
          제1유형(출처표시)
        </p>
      </div>
    </div>
  );
}
