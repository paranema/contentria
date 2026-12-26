import type { Metadata } from 'next';
import Link from 'next/link';
import { ExternalLink, Scale } from 'lucide-react';
import { getAssemblyBills } from '@/features/curation/api/assemblyBills';
import AssemblyTermBadge from '@/features/curation/components/AssemblyTermBadge';
import CurationDatePicker from '@/features/curation/components/CurationDatePicker';
import { simplifyCommittee, simplifyProcResult } from '@/features/curation/lib/assemblyTerms';
import { PATHS } from '@/shared/constants/paths';

export const metadata: Metadata = {
  title: '국회 법안',
  description:
    '매일 오전 7시 30분(KST) 열린국회정보 Open API에서 수집되는 국회 발의 법률안과 쉬운 한국어 요약을 확인하세요.',
};

function buildBillsHref(params: { date?: string | null; category?: string | null }): string {
  const qs = new URLSearchParams();
  if (params.date) qs.set('date', params.date);
  if (params.category) qs.set('category', params.category);
  const query = qs.toString();
  return query ? `${PATHS.BILLS}?${query}` : PATHS.BILLS;
}

export default async function AssemblyBillsPage({
  searchParams,
}: {
  searchParams: Promise<{ date?: string; category?: string }>;
}) {
  const { date, category } = await searchParams;
  const bills = await getAssemblyBills({ date, category, limit: 20 });
  const activeCategory = category?.trim() || null;

  return (
    <div className="bg-gray-50/40 py-6 md:py-8">
      <div className="mx-auto max-w-6xl px-4 sm:px-6">
        <div className="mb-4 flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <div className="inline-flex items-center gap-1.5 text-xs font-semibold text-indigo-600">
              <Scale className="h-3.5 w-3.5" />
              <span>DAILY NATIONAL ASSEMBLY BILLS</span>
            </div>
            <h1 className="mt-1 text-2xl font-extrabold tracking-tight text-gray-900">국회 법안</h1>
            <p className="mt-0.5 break-keep text-sm text-gray-500">
              매일 오전 7시 30분(KST) 열린국회정보 공식 Open API에서 수집한 최근 발의 법률안을
              중립적 핵심 요약과 함께 최근 30일간 살펴볼 수 있습니다.
            </p>
          </div>

          <CurationDatePicker
            basePath={PATHS.BILLS}
            availableDates={bills.availableDates}
            selectedDate={bills.trendDate}
            extraParams={{ category: activeCategory }}
          />
        </div>

        {bills.categories.length > 0 && (
          <div className="mb-4 flex flex-wrap items-center gap-1.5">
            <Link
              href={buildBillsHref({ date: bills.trendDate, category: null })}
              className={`rounded-full px-3 py-1 text-xs font-semibold transition-colors ${
                activeCategory === null
                  ? 'bg-gray-900 text-white'
                  : 'border border-gray-200 bg-white text-gray-600 hover:border-gray-300 hover:text-gray-900'
              }`}
            >
              전체
            </Link>
            {bills.categories.map((cat) => {
              const isSelected = activeCategory?.toLowerCase() === cat.toLowerCase();
              return (
                <Link
                  key={cat}
                  href={buildBillsHref({ date: bills.trendDate, category: cat })}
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

        {bills.items.length === 0 ? (
          <div className="rounded-2xl border border-gray-200/80 bg-white px-6 py-16 text-center shadow-sm">
            <Scale className="mx-auto h-8 w-8 text-gray-300" />
            <p className="mt-3 text-sm font-semibold text-gray-800">
              아직 수집된 국회 법안 데이터가 없습니다
            </p>
            <p className="mt-1 text-xs text-gray-500">
              매일 오전 7시 30분(KST) 배치 실행 후 최신 발의 법률안 요약이 자동으로 표시됩니다.
            </p>
          </div>
        ) : (
          <ul className="grid grid-cols-1 gap-3 md:grid-cols-2">
            {bills.items.map((item) => {
              const statusTerm = simplifyProcResult(item.procResult);
              const committeeTerm = simplifyCommittee(item.committee);

              return (
                <li
                  key={item.billId}
                  className="flex flex-col rounded-2xl border border-gray-200/80 bg-white p-4 shadow-sm transition-colors hover:border-indigo-200"
                >
                  <div className="flex items-center justify-between gap-2">
                    <div className="flex flex-wrap items-center gap-1.5">
                      <span className="rounded-full bg-indigo-50 px-2.5 py-0.5 text-[11px] font-semibold text-indigo-700">
                        {item.category}
                      </span>
                      <AssemblyTermBadge
                        label={statusTerm.label}
                        description={statusTerm.description}
                        variant="status"
                      />
                    </div>

                    <a
                      href={item.detailUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex shrink-0 items-center gap-1 text-xs font-medium text-gray-400 transition-colors hover:text-indigo-600"
                    >
                      <span>원문</span>
                      <ExternalLink className="h-3 w-3" />
                    </a>
                  </div>

                  <a
                    href={item.detailUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="mt-2 block break-keep text-[15px] font-bold leading-snug text-gray-900 transition-colors hover:text-indigo-600"
                  >
                    {item.easyTitle || item.billName}
                  </a>

                  {item.easyTitle && (
                    <p className="mt-0.5 break-keep text-xs text-gray-400">{item.billName}</p>
                  )}

                  <div className="mt-1 flex flex-wrap items-center gap-x-1.5 gap-y-0.5 text-xs text-gray-500">
                    <AssemblyTermBadge
                      label={committeeTerm.label}
                      description={committeeTerm.description}
                      variant="committee"
                    />
                    <span className="text-gray-300">·</span>
                    <span>{item.proposer}</span>
                    {item.proposeDate && (
                      <>
                        <span className="text-gray-300">·</span>
                        <span className="tabular-nums text-gray-400">{item.proposeDate}</span>
                      </>
                    )}
                  </div>

                  {item.summaryKo && (
                    <p className="mt-2 line-clamp-3 break-keep text-[13px] leading-relaxed text-gray-600">
                      {item.summaryKo}
                    </p>
                  )}

                  <div className="mt-auto flex flex-wrap items-center justify-between gap-2 pt-3">
                    <div className="flex flex-wrap items-center gap-1.5">
                      {item.tags.map((tag) => (
                        <span
                          key={tag}
                          className="rounded-md bg-slate-100/80 px-2 py-0.5 text-[11px] font-medium text-slate-600"
                        >
                          #{tag}
                        </span>
                      ))}
                    </div>
                    <span className="text-[11px] tabular-nums text-gray-400">
                      의안 {item.billNo}
                    </span>
                  </div>
                </li>
              );
            })}
          </ul>
        )}

        <p className="mt-6 text-center text-xs text-gray-400">
          출처: 대한민국 국회 열린국회정보 Open API · 의안정보시스템
        </p>
      </div>
    </div>
  );
}
