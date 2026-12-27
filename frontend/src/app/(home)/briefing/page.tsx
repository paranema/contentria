import type { Metadata } from 'next';
import Link from 'next/link';
import { ExternalLink, Landmark } from 'lucide-react';
import { getPolicyNews } from '@/features/curation/api/policyNews';
import CurationDatePicker from '@/features/curation/components/CurationDatePicker';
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
  const policyNews = await getPolicyNews({ date, category, limit: 20 });
  const activeCategory = category?.trim() || null;

  return (
    <div className="bg-gray-50/40 py-6 md:py-8">
      <div className="mx-auto max-w-7xl px-4 sm:px-6">
        <div className="mb-4 flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <div className="inline-flex items-center gap-1.5 text-xs font-semibold text-indigo-600">
              <Landmark className="h-3.5 w-3.5" />
              <span>DAILY POLICY BRIEFING</span>
            </div>
            <h1 className="mt-1 text-2xl font-extrabold tracking-tight text-gray-900">
              정책 브리핑
            </h1>
            <p className="mt-0.5 break-keep text-sm text-gray-500">
              매일 오전 7시 20분(KST) 대한민국 정책브리핑(공공누리 제1유형) 공식 API에서 수집한
              부처별 정책 발표를 중립적 핵심 요약과 함께 최근 30일간 제공합니다. 주말·공휴일 등 신규
              발표가 없는 날은 수집을 건너뛰고 가장 최근 발표일을 표시합니다.
            </p>
          </div>

          <CurationDatePicker
            basePath={PATHS.BRIEFING}
            availableDates={policyNews.availableDates}
            selectedDate={policyNews.trendDate}
            extraParams={{ category: activeCategory }}
          />
        </div>

        {policyNews.categories.length > 0 && (
          <div className="mb-4 flex flex-wrap items-center gap-1.5">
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
          <ul className="grid grid-cols-1 gap-3 md:grid-cols-2">
            {policyNews.items.map((item) => (
              <li
                key={item.newsId}
                className="flex flex-col rounded-2xl border border-gray-200/80 bg-white p-4 shadow-sm transition-colors hover:border-indigo-200"
              >
                <div className="flex items-center justify-between gap-2">
                  <div className="flex min-w-0 flex-wrap items-center gap-1.5">
                    <span className="rounded-full bg-indigo-50 px-2.5 py-0.5 text-[11px] font-semibold text-indigo-700">
                      {item.category}
                    </span>
                    <span className="truncate text-xs font-medium text-gray-500">
                      {item.ministry}
                    </span>
                  </div>

                  <a
                    href={item.articleUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="inline-flex shrink-0 items-center gap-1 text-xs font-medium text-gray-400 transition-colors hover:text-indigo-600"
                  >
                    <span>원문</span>
                    <ExternalLink className="h-3 w-3" />
                  </a>
                </div>

                <a
                  href={item.articleUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="mt-2 block break-keep text-[15px] font-bold leading-snug text-gray-900 transition-colors hover:text-indigo-600"
                >
                  {item.title}
                </a>

                {item.summaryKo && (
                  <p className="mt-1.5 line-clamp-3 break-keep text-[13px] leading-relaxed text-gray-600">
                    {item.summaryKo}
                  </p>
                )}

                {item.tags.length > 0 && (
                  <div className="mt-auto flex flex-wrap items-center gap-1.5 pt-3">
                    {item.tags.map((tag) => (
                      <span
                        key={tag}
                        className="rounded-md bg-slate-100/80 px-2 py-0.5 text-[11px] font-medium text-slate-600"
                      >
                        #{tag}
                      </span>
                    ))}
                  </div>
                )}
              </li>
            ))}
          </ul>
        )}

        <p className="mt-6 text-center text-xs text-gray-400">
          출처: 문화체육관광부 대한민국 정책브리핑(korea.kr) 공공데이터포털 OpenAPI · 공공누리
          제1유형(출처표시)
        </p>
      </div>
    </div>
  );
}
