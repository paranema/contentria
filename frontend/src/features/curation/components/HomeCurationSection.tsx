'use client';

import { useState } from 'react';
import Link from 'next/link';
import {
  ArrowRight,
  ArrowUp,
  ExternalLink,
  Flame,
  Landmark,
  MessageSquare,
  Newspaper,
  Scale,
  Sparkles,
  Star,
} from 'lucide-react';
import { PATHS } from '@/shared/constants/paths';
import { simplifyCommittee, simplifyProcResult } from '../lib/assemblyTerms';
import { formatCompactCount } from '../lib/formatCount';
import { AssemblyBillPage, GithubTrendsPage, HackerNewsPage, PolicyNewsPage } from '../types';
import LanguageBadge from './LanguageBadge';
import RankDeltaBadge from './RankDeltaBadge';

type CurationTab = 'trends' | 'news' | 'briefing' | 'bills';

interface HomeCurationSectionProps {
  trends: GithubTrendsPage;
  news: HackerNewsPage;
  policyNews: PolicyNewsPage;
  assemblyBills: AssemblyBillPage;
}

/**
 * 통합 홈 화면 상단에 노출하는 일간 큐레이션 섹션입니다.
 * 하나의 카드 안에서 `GitHub 트렌드`, `개발 뉴스`, `정책 브리핑`, `국회 법안` Top 10을 탭으로 전환해
 * 홈 세로 길이를 지키면서 네 큐레이션을 모두 빠르게 탐색할 수 있게 합니다.
 */
export default function HomeCurationSection({
  trends,
  news,
  policyNews,
  assemblyBills,
}: HomeCurationSectionProps) {
  const hasTrends = trends.items.length > 0;
  const hasNews = news.items.length > 0;
  const hasPolicyNews = policyNews.items.length > 0;
  const hasBills = assemblyBills.items.length > 0;
  const defaultTab: CurationTab = hasTrends
    ? 'trends'
    : hasNews
      ? 'news'
      : hasPolicyNews
        ? 'briefing'
        : 'bills';
  const [activeTab, setActiveTab] = useState<CurationTab>(defaultTab);

  if (!hasTrends && !hasNews && !hasPolicyNews && !hasBills) {
    return null;
  }

  const currentTab: CurationTab =
    (activeTab === 'trends' && hasTrends) ||
    (activeTab === 'news' && hasNews) ||
    (activeTab === 'briefing' && hasPolicyNews) ||
    (activeTab === 'bills' && hasBills)
      ? activeTab
      : defaultTab;

  const activeDate =
    currentTab === 'trends'
      ? trends.trendDate
      : currentTab === 'news'
        ? news.trendDate
        : currentTab === 'briefing'
          ? policyNews.trendDate
          : assemblyBills.trendDate;
  const viewAllHref =
    currentTab === 'trends'
      ? PATHS.TRENDS
      : currentTab === 'news'
        ? PATHS.NEWS
        : currentTab === 'briefing'
          ? PATHS.BRIEFING
          : PATHS.BILLS;
  const viewAllLabel =
    currentTab === 'trends'
      ? '전체 보기 (Top 25)'
      : currentTab === 'news'
        ? '전체 보기 (Top 20)'
        : currentTab === 'briefing'
          ? '전체 보기 (브리핑)'
          : '전체 보기 (국회 법안)';

  return (
    <section aria-label="오늘의 주요 소식" className="mb-8 overflow-x-clip sm:mb-12">
      <div className="mb-3 flex items-center justify-between gap-2 border-b border-gray-200/80 pb-2.5 sm:mb-5 sm:items-end sm:gap-4 sm:pb-4">
        <div className="min-w-0">
          <span className="hidden items-center gap-1.5 text-xs font-bold tracking-wide text-indigo-600 sm:inline-flex">
            <Sparkles className="h-3.5 w-3.5" />
            <span>오늘의 큐레이션</span>
          </span>
          <div className="flex items-center gap-2 sm:mt-1">
            <h2 className="text-lg font-bold tracking-tight text-gray-900 sm:text-2xl">
              오늘의 주요 소식
            </h2>
            {activeDate && (
              <span className="rounded-full bg-gray-100 px-2 py-0.5 text-[11px] font-medium tabular-nums text-gray-500 sm:hidden">
                {activeDate.slice(5)}
              </span>
            )}
          </div>
          <p className="mt-1 hidden break-keep text-sm text-gray-500 sm:block">
            매일 아침 수집되는 오픈소스, 개발 뉴스, 정책 브리핑과 국회 법안을 한눈에 살펴봅니다.
          </p>
        </div>

        <div className="flex shrink-0 items-center gap-3">
          {activeDate && (
            <span className="hidden rounded-full bg-gray-100 px-2.5 py-0.5 text-[11px] font-medium tabular-nums text-gray-500 sm:inline-block">
              {activeDate}
            </span>
          )}
          <Link
            href={viewAllHref}
            className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 transition-colors hover:text-indigo-700"
          >
            <span className="sm:hidden">전체 보기</span>
            <span className="hidden sm:inline">{viewAllLabel}</span>
            <ArrowRight className="h-3.5 w-3.5" />
          </Link>
        </div>
      </div>

      <div className="mb-3 sm:mb-4">
        <div
          role="tablist"
          aria-label="큐레이션 종류"
          className="grid w-full grid-cols-2 gap-1 rounded-xl bg-gray-100 p-1 sm:inline-flex sm:w-auto sm:items-center"
        >
          <button
            type="button"
            role="tab"
            aria-selected={currentTab === 'trends'}
            onClick={() => setActiveTab('trends')}
            disabled={!hasTrends}
            className={`inline-flex shrink-0 items-center justify-center gap-1.5 whitespace-nowrap rounded-lg px-3 py-1.5 text-xs font-bold transition-colors sm:justify-start sm:text-sm ${
              currentTab === 'trends'
                ? 'bg-white text-indigo-600 shadow-sm'
                : 'text-gray-600 hover:text-gray-900 disabled:cursor-not-allowed disabled:opacity-40'
            }`}
          >
            <Flame className="h-3.5 w-3.5" />
            <span>GitHub 트렌드</span>
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={currentTab === 'news'}
            onClick={() => setActiveTab('news')}
            disabled={!hasNews}
            className={`inline-flex shrink-0 items-center justify-center gap-1.5 whitespace-nowrap rounded-lg px-3 py-1.5 text-xs font-bold transition-colors sm:justify-start sm:text-sm ${
              currentTab === 'news'
                ? 'bg-white text-indigo-600 shadow-sm'
                : 'text-gray-600 hover:text-gray-900 disabled:cursor-not-allowed disabled:opacity-40'
            }`}
          >
            <Newspaper className="h-3.5 w-3.5" />
            <span>개발 뉴스</span>
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={currentTab === 'briefing'}
            onClick={() => setActiveTab('briefing')}
            disabled={!hasPolicyNews}
            className={`inline-flex shrink-0 items-center justify-center gap-1.5 whitespace-nowrap rounded-lg px-3 py-1.5 text-xs font-bold transition-colors sm:justify-start sm:text-sm ${
              currentTab === 'briefing'
                ? 'bg-white text-indigo-600 shadow-sm'
                : 'text-gray-600 hover:text-gray-900 disabled:cursor-not-allowed disabled:opacity-40'
            }`}
          >
            <Landmark className="h-3.5 w-3.5" />
            <span>정책 브리핑</span>
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={currentTab === 'bills'}
            onClick={() => setActiveTab('bills')}
            disabled={!hasBills}
            className={`inline-flex shrink-0 items-center justify-center gap-1.5 whitespace-nowrap rounded-lg px-3 py-1.5 text-xs font-bold transition-colors sm:justify-start sm:text-sm ${
              currentTab === 'bills'
                ? 'bg-white text-indigo-600 shadow-sm'
                : 'text-gray-600 hover:text-gray-900 disabled:cursor-not-allowed disabled:opacity-40'
            }`}
          >
            <Scale className="h-3.5 w-3.5" />
            <span>국회 법안</span>
          </button>
        </div>
      </div>

      {currentTab === 'trends' ? (
        <div className="grid grid-cols-1 gap-2.5 md:grid-cols-2">
          {trends.items.map((item) => {
            const summary =
              item.summaryKo || item.description || '설명이 등록되지 않은 저장소입니다.';
            const isTop3 = item.rank <= 3;

            return (
              <a
                key={item.repoFullName}
                href={item.repoUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="shadow-xs group flex items-start gap-3 rounded-xl border border-gray-200/80 bg-white px-3.5 py-2.5 transition-colors hover:border-indigo-200 hover:bg-indigo-50/20 sm:px-4 sm:py-3"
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
                    hasPreviousDate={trends.hasPreviousDate}
                  />
                </div>

                <div className="min-w-0 flex-1">
                  <div className="flex items-center justify-between gap-2">
                    <span className="truncate text-sm font-semibold text-gray-900 transition-colors group-hover:text-indigo-600">
                      {item.repoFullName}
                    </span>
                    <span
                      title={`${item.totalStars.toLocaleString()} stars`}
                      className="inline-flex shrink-0 items-center gap-1 text-[11px] font-medium tabular-nums text-gray-500"
                    >
                      <Star className="h-3 w-3 fill-gray-400 text-gray-400" />
                      {formatCompactCount(item.totalStars)}
                    </span>
                  </div>

                  <p className="mt-0.5 line-clamp-1 break-keep text-xs text-gray-600">{summary}</p>

                  <div className="mt-1 flex items-center gap-2 text-[11px] text-gray-400">
                    {item.language && <LanguageBadge language={item.language} size="xs" />}
                    <ExternalLink className="ml-auto h-3 w-3 opacity-0 transition-opacity group-hover:opacity-100" />
                  </div>
                </div>
              </a>
            );
          })}
        </div>
      ) : currentTab === 'news' ? (
        <div className="grid grid-cols-1 gap-2.5 md:grid-cols-2">
          {news.items.map((item) => {
            const headline = item.titleKo || item.titleEn;
            const summary = item.summaryKo || item.titleEn;
            const isTop3 = item.rank <= 3;

            return (
              <a
                key={item.hnItemId}
                href={item.articleUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="shadow-xs group flex items-start gap-3 rounded-xl border border-gray-200/80 bg-white px-3.5 py-2.5 transition-colors hover:border-indigo-200 hover:bg-indigo-50/20 sm:px-4 sm:py-3"
              >
                <span
                  className={`mt-0.5 flex h-6 w-6 shrink-0 items-center justify-center rounded-md text-xs font-bold tabular-nums ${
                    isTop3
                      ? 'bg-indigo-600 text-white'
                      : 'bg-white text-gray-500 ring-1 ring-inset ring-gray-200'
                  }`}
                >
                  {item.rank}
                </span>

                <div className="min-w-0 flex-1">
                  <div className="flex items-center justify-between gap-2">
                    <span className="truncate text-sm font-semibold text-gray-900 transition-colors group-hover:text-indigo-600">
                      {headline}
                    </span>
                    <span
                      title={`Hacker News 추천 ${item.score.toLocaleString()}건`}
                      className="inline-flex shrink-0 items-center gap-0.5 text-[11px] font-medium tabular-nums text-gray-500"
                    >
                      <ArrowUp className="h-3 w-3 text-gray-400" />
                      <span>추천 {formatCompactCount(item.score)}</span>
                    </span>
                  </div>

                  <p className="mt-0.5 line-clamp-1 break-keep text-xs text-gray-600">{summary}</p>

                  <div className="mt-1 flex items-center gap-2 text-[11px] text-gray-400">
                    <span className="rounded bg-indigo-50/80 px-1.5 py-0.5 text-[10px] font-semibold text-indigo-700">
                      {item.category}
                    </span>
                    <span className="truncate font-medium text-gray-500">{item.sourceDomain}</span>
                    <span
                      title={`Hacker News 댓글 ${item.commentCount.toLocaleString()}개`}
                      className="inline-flex shrink-0 items-center gap-0.5 tabular-nums"
                    >
                      <MessageSquare className="h-2.5 w-2.5" />
                      <span>댓글 {formatCompactCount(item.commentCount)}개</span>
                    </span>
                    <ExternalLink className="ml-auto h-3 w-3 shrink-0 opacity-0 transition-opacity group-hover:opacity-100" />
                  </div>
                </div>
              </a>
            );
          })}
        </div>
      ) : currentTab === 'briefing' ? (
        <div className="grid grid-cols-1 gap-2.5 md:grid-cols-2">
          {policyNews.items.map((item) => {
            const summary = item.summaryKo || item.title;

            return (
              <a
                key={item.newsId}
                href={item.articleUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="shadow-xs group flex items-start gap-3 rounded-xl border border-gray-200/80 bg-white px-3.5 py-2.5 transition-colors hover:border-indigo-200 hover:bg-indigo-50/20 sm:px-4 sm:py-3"
              >
                <div className="min-w-0 flex-1">
                  <div className="flex items-center justify-between gap-2">
                    <span className="truncate text-sm font-semibold text-gray-900 transition-colors group-hover:text-indigo-600">
                      {item.title}
                    </span>
                    <span className="shrink-0 truncate rounded bg-slate-100 px-1.5 py-0.5 text-[10px] font-medium text-slate-600">
                      {item.ministry}
                    </span>
                  </div>

                  <p className="mt-0.5 line-clamp-1 break-keep text-xs text-gray-600">{summary}</p>

                  <div className="mt-1 flex items-center gap-2 text-[11px] text-gray-400">
                    <span className="rounded bg-indigo-50/80 px-1.5 py-0.5 text-[10px] font-semibold text-indigo-700">
                      {item.category}
                    </span>
                    <span>대한민국 정책브리핑</span>
                    <ExternalLink className="ml-auto h-3 w-3 shrink-0 opacity-0 transition-opacity group-hover:opacity-100" />
                  </div>
                </div>
              </a>
            );
          })}
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-2.5 md:grid-cols-2">
          {assemblyBills.items.map((item) => {
            const committeeLabel = simplifyCommittee(item.committee).label;
            const statusLabel = simplifyProcResult(item.procResult).label;
            const summary = item.summaryKo || `${item.proposer} 발의 · ${committeeLabel}`;

            return (
              <a
                key={item.billId}
                href={item.detailUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="shadow-xs group flex items-start gap-3 rounded-xl border border-gray-200/80 bg-white px-3.5 py-2.5 transition-colors hover:border-indigo-200 hover:bg-indigo-50/20 sm:px-4 sm:py-3"
              >
                <div className="min-w-0 flex-1">
                  <div className="flex items-center justify-between gap-2">
                    <span className="truncate text-sm font-semibold text-gray-900 transition-colors group-hover:text-indigo-600">
                      {item.easyTitle || item.billName}
                    </span>
                    <span className="shrink-0 truncate rounded bg-amber-50 px-1.5 py-0.5 text-[10px] font-semibold text-amber-800">
                      {statusLabel}
                    </span>
                  </div>

                  <p className="mt-0.5 line-clamp-1 break-keep text-xs text-gray-600">{summary}</p>

                  <div className="mt-1 flex items-center gap-2 text-[11px] text-gray-400">
                    <span className="rounded bg-indigo-50/80 px-1.5 py-0.5 text-[10px] font-semibold text-indigo-700">
                      {item.category}
                    </span>
                    <span className="truncate font-medium text-gray-500">{committeeLabel}</span>
                    <span className="hidden truncate sm:inline">{item.proposer}</span>
                    <ExternalLink className="ml-auto h-3 w-3 shrink-0 opacity-0 transition-opacity group-hover:opacity-100" />
                  </div>
                </div>
              </a>
            );
          })}
        </div>
      )}
    </section>
  );
}
