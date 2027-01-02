'use client';

import { Building2, ExternalLink, FileText, TrendingDown, TrendingUp, Users } from 'lucide-react';
import type { CompanyFinancialsSummary } from '../types';

interface CompanyFinancialsCardProps {
  companyName: string;
  financials: CompanyFinancialsSummary;
}

function formatKrwCompact(amount: number | null | undefined): string {
  if (amount === null || amount === undefined) return '-';
  const sign = amount < 0 ? '-' : '';
  const abs = Math.abs(amount);

  const jo = Math.floor(abs / 1_000_000_000_000);
  const eok = Math.round((abs % 1_000_000_000_000) / 100_000_000);

  if (jo > 0) {
    if (eok === 0) return `${sign}${jo.toLocaleString()}조 원`;
    if (eok >= 10_000) return `${sign}${(jo + 1).toLocaleString()}조 원`;
    return `${sign}${jo.toLocaleString()}조 ${eok.toLocaleString()}억`;
  }

  const totalEok = Math.round(abs / 100_000_000);
  if (totalEok > 0) {
    return `${sign}${totalEok.toLocaleString()}억 원`;
  }

  const totalMan = Math.round(abs / 10_000);
  if (totalMan > 0) {
    return `${sign}${totalMan.toLocaleString()}만 원`;
  }

  return `${sign}${abs.toLocaleString()}원`;
}

function formatSalaryKrw(amount: number): string {
  const eok = Math.floor(amount / 100_000_000);
  const man = Math.round((amount % 100_000_000) / 10_000);
  if (eok > 0 && man > 0) return `${eok}억 ${man.toLocaleString()}만 원`;
  if (eok > 0) return `${eok}억 원`;
  return `${Math.round(amount / 10_000).toLocaleString()}만 원`;
}

/**
 * 2단계 공고 상세 패널에 표시하는 기업 최근 결산 실적(DART 공시) 요약 카드입니다.
 * 매출액(전년 대비 증감률), 영업이익(흑자·적자), 당기순이익 및 상장사 임직원·1인 평균 급여를 표시합니다.
 */
export default function CompanyFinancialsCard({
  companyName,
  financials,
}: CompanyFinancialsCardProps) {
  const hasNumeric =
    financials.fiscalYear !== null &&
    financials.fiscalYear !== undefined &&
    (financials.revenueKrw !== null ||
      financials.operatingProfitKrw !== null ||
      financials.netIncomeKrw !== null);

  if (!hasNumeric && financials.auditReportUrl) {
    return (
      <div className="rounded-2xl border border-gray-200/80 bg-white p-4 shadow-sm sm:p-5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="min-w-0">
            <div className="flex items-center gap-1.5 text-xs font-bold text-gray-900">
              <FileText className="h-3.5 w-3.5 text-indigo-600" />
              <span>{companyName} DART 감사보고서</span>
            </div>
            <p className="mt-0.5 text-xs text-gray-500">
              {financials.auditReportName || '최신 외부감사 보고서'} · 출처: 금융감독원 DART
            </p>
          </div>
          <a
            href={financials.auditReportUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex shrink-0 items-center gap-1 rounded-lg border border-gray-200 bg-white px-3 py-1.5 text-xs font-semibold text-gray-700 transition-colors hover:border-indigo-200 hover:text-indigo-600"
          >
            <span>감사보고서 보기</span>
            <ExternalLink className="h-3 w-3" />
          </a>
        </div>
      </div>
    );
  }

  if (!hasNumeric) {
    return null;
  }

  const growth = financials.revenueGrowthPct;
  const op = financials.operatingProfitKrw;

  return (
    <div className="rounded-2xl border border-gray-200/80 bg-white p-4 shadow-sm sm:p-5">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-1.5 text-xs font-bold text-gray-900">
          <Building2 className="h-3.5 w-3.5 text-indigo-600" />
          <span>{companyName} 최근 실적</span>
        </div>
        <span className="text-[11px] text-gray-400">
          {financials.fiscalYear}년 결산 · 출처: 금융감독원 DART
        </span>
      </div>

      <div className="mt-3 grid grid-cols-1 gap-2.5 sm:grid-cols-3">
        {/* 매출액 + 전년 대비 증감률 */}
        <div className="rounded-xl border border-gray-100 bg-gray-50/70 px-3.5 py-2.5">
          <div className="flex items-center justify-between gap-1">
            <span className="text-[11px] font-medium text-gray-500">매출액</span>
            {growth !== null && growth !== undefined && (
              <span
                className={`inline-flex items-center gap-0.5 rounded-full px-1.5 py-0.5 text-[10px] font-bold tabular-nums ${
                  growth >= 0 ? 'bg-emerald-50 text-emerald-700' : 'bg-amber-50 text-amber-700'
                }`}
              >
                {growth >= 0 ? (
                  <TrendingUp className="h-2.5 w-2.5" />
                ) : (
                  <TrendingDown className="h-2.5 w-2.5" />
                )}
                {growth >= 0 ? `+${growth}%` : `${growth}%`}
              </span>
            )}
          </div>
          <p className="mt-1 text-sm font-extrabold tabular-nums text-gray-900">
            {formatKrwCompact(financials.revenueKrw)}
          </p>
        </div>

        {/* 영업이익 */}
        <div className="rounded-xl border border-gray-100 bg-gray-50/70 px-3.5 py-2.5">
          <div className="flex items-center justify-between gap-1">
            <span className="text-[11px] font-medium text-gray-500">영업이익</span>
            {op !== null && op !== undefined && (
              <span
                className={`rounded-full px-1.5 py-0.5 text-[10px] font-bold ${
                  op >= 0 ? 'bg-emerald-50 text-emerald-700' : 'bg-amber-50 text-amber-700'
                }`}
              >
                {op >= 0 ? '흑자' : '적자'}
              </span>
            )}
          </div>
          <p
            className={`mt-1 text-sm font-extrabold tabular-nums ${
              op !== null && op !== undefined && op < 0 ? 'text-amber-700' : 'text-gray-900'
            }`}
          >
            {formatKrwCompact(op)}
          </p>
        </div>

        {/* 당기순이익 */}
        <div className="rounded-xl border border-gray-100 bg-gray-50/70 px-3.5 py-2.5">
          <span className="text-[11px] font-medium text-gray-500">순이익</span>
          <p
            className={`mt-1 text-sm font-extrabold tabular-nums ${
              financials.netIncomeKrw !== null &&
              financials.netIncomeKrw !== undefined &&
              financials.netIncomeKrw < 0
                ? 'text-amber-700'
                : 'text-gray-900'
            }`}
          >
            {formatKrwCompact(financials.netIncomeKrw)}
          </p>
        </div>
      </div>

      {(financials.employeeCount || financials.avgSalaryKrw) && (
        <div className="mt-3 flex flex-wrap items-center gap-x-4 gap-y-1 border-t border-gray-100 pt-2.5 text-xs text-gray-600">
          <span className="inline-flex items-center gap-1 font-medium text-gray-500">
            <Users className="h-3.5 w-3.5 text-gray-400" />
            <span>사업보고서 공시</span>
          </span>
          {financials.employeeCount && (
            <span>
              임직원{' '}
              <strong className="font-bold tabular-nums text-gray-900">
                {financials.employeeCount.toLocaleString()}명
              </strong>
            </span>
          )}
          {financials.avgSalaryKrw && (
            <span>
              1인 평균 급여{' '}
              <strong className="font-bold tabular-nums text-gray-900">
                {formatSalaryKrw(financials.avgSalaryKrw)}
              </strong>
            </span>
          )}
        </div>
      )}
    </div>
  );
}
