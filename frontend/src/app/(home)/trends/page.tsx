import type { Metadata } from 'next';
import Link from 'next/link';
import { Flame } from 'lucide-react';
import { getGithubTrends } from '@/features/curation/api/trends';
import CurationDatePicker from '@/features/curation/components/CurationDatePicker';
import GithubTrendsList from '@/features/curation/components/GithubTrendsList';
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
              매일 오전 7시(KST) 수집되는 일간 인기 오픈소스 Top 25입니다. 항목을 클릭하면 등장
              배경과 활용 사례를 확인할 수 있습니다.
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
          <GithubTrendsList items={trends.items} hasPreviousDate={trends.hasPreviousDate} />
        )}
      </div>
    </div>
  );
}
