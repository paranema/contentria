'use client';

import { useState } from 'react';
import Link from 'next/link';
import { Eye, FileText, Loader2, Users } from 'lucide-react';
import { useDashboard } from '../hooks/useDashboard';
import { DASHBOARD_RANGE } from '../queryKeys';
import { DashboardRange } from '../types';
import PopularPostList from './PopularPostList';
import ReferrerList from './ReferrerList';
import StatGroupCard from './StatGroupCard';
import TrafficChart, { TRAFFIC_SERIES } from './TrafficChart';

interface DashboardProps {
  blogSlug: string;
  /** 페이지에서 member 컨텍스트로부터 조합한 블로그 소유자 표시 이름입니다. */
  ownerName: string | null;
}

const RANGE_OPTIONS: { value: DashboardRange; label: string }[] = [
  { value: '2weeks', label: '14일' },
  { value: '30days', label: '30일' },
  { value: '90days', label: '90일' },
];

/** 단일 API 응답으로 조합된 블로그 관리 대시보드를 렌더링합니다. (analytics 01-rules 흐름 3) */
export default function Dashboard({ blogSlug, ownerName }: DashboardProps) {
  const [range, setRange] = useState<DashboardRange>(DASHBOARD_RANGE);
  const { data, isFetching } = useDashboard(blogSlug, range);
  const stats = data?.summary;
  const publishedPosts = data?.publishedPosts ?? 0;
  const selectedRangeLabel =
    RANGE_OPTIONS.find((option) => option.value === range)?.label ?? '30일';

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-gray-900">블로그관리 홈</h1>
          <p className="mt-1 text-sm text-gray-500">
            안녕하세요, {ownerName || '회원'}님. 오늘의 블로그 방문 추이와 인기 글을 확인하세요.
          </p>
        </div>

        <Link
          href="/dashboard/posts"
          className="inline-flex w-fit items-center gap-1.5 rounded-xl border border-gray-200/80 bg-white px-3.5 py-2 text-xs font-medium text-gray-700 shadow-sm transition-colors hover:bg-gray-50 hover:text-indigo-600"
        >
          <FileText className="h-3.5 w-3.5 text-indigo-600" />
          <span>발행된 글</span>
          <span className="font-bold tabular-nums text-gray-900">
            {publishedPosts.toLocaleString()}개
          </span>
        </Link>
      </div>

      {/* 조회수와 방문자 지표를 각각 오늘·어제·누적 3열 카드로 표시합니다. */}
      <div className="grid grid-cols-1 gap-5 lg:grid-cols-2">
        <StatGroupCard
          title="조회수"
          icon={<Eye className="h-4 w-4" />}
          items={[
            { label: '오늘', value: stats?.todayViews ?? 0, highlight: true },
            { label: '어제', value: stats?.yesterdayViews ?? 0 },
            { label: '누적', value: stats?.totalViews ?? 0 },
          ]}
        />
        <StatGroupCard
          title="방문자 수"
          icon={<Users className="h-4 w-4" />}
          items={[
            { label: '오늘', value: stats?.todayVisitors ?? 0, highlight: true },
            { label: '어제', value: stats?.yesterdayVisitors ?? 0 },
            { label: '누적', value: stats?.totalVisitors ?? 0 },
          ]}
        />
      </div>

      {/* 일별 트래픽 추이 차트 */}
      <div className="rounded-2xl border border-gray-200/80 bg-white p-6 shadow-sm">
        <div className="mb-5 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex flex-wrap items-center gap-4">
            <div className="flex items-center gap-2">
              <h2 className="text-base font-bold text-gray-900">트래픽 추이</h2>
              {isFetching && <Loader2 className="h-3.5 w-3.5 animate-spin text-indigo-500" />}
            </div>
            <div className="flex items-center gap-3">
              {TRAFFIC_SERIES.map((series) => (
                <span key={series.key} className="flex items-center gap-1.5 text-xs text-gray-500">
                  <span
                    className="h-2 w-2 rounded-full"
                    style={{ backgroundColor: series.color }}
                  />
                  {series.name}
                </span>
              ))}
            </div>
          </div>

          <div
            role="tablist"
            aria-label="조회 기간 선택"
            className="flex w-fit items-center gap-1 rounded-xl bg-gray-100 p-1"
          >
            {RANGE_OPTIONS.map((option) => {
              const active = range === option.value;
              return (
                <button
                  key={option.value}
                  type="button"
                  role="tab"
                  aria-selected={active}
                  onClick={() => setRange(option.value)}
                  className={`rounded-lg px-3 py-1 text-xs font-semibold transition-colors ${
                    active
                      ? 'bg-white text-gray-900 shadow-sm'
                      : 'text-gray-500 hover:text-gray-900'
                  }`}
                >
                  {option.label}
                </button>
              );
            })}
          </div>
        </div>

        {isFetching && !data ? (
          <div className="flex h-[280px] items-center justify-center">
            <Loader2 className="h-7 w-7 animate-spin text-indigo-500" />
          </div>
        ) : (
          <TrafficChart data={data?.trend ?? []} />
        )}
      </div>

      {/* 인기 게시글 Top 5 및 유입 경로 */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="rounded-2xl border border-gray-200/80 bg-white p-6 shadow-sm">
          <div className="mb-4 flex items-baseline justify-between gap-2">
            <div>
              <h2 className="text-base font-bold text-gray-900">인기 게시글</h2>
              <p className="mt-0.5 text-xs text-gray-500">최근 30일 조회수 기준 상위 5개 글</p>
            </div>
          </div>
          <PopularPostList posts={data?.popularPosts ?? []} blogSlug={blogSlug} />
        </div>

        <div className="rounded-2xl border border-gray-200/80 bg-white p-6 shadow-sm">
          <div className="mb-4 flex items-baseline justify-between gap-2">
            <div>
              <h2 className="text-base font-bold text-gray-900">유입 경로</h2>
              <p className="mt-0.5 text-xs text-gray-500">
                최근 {selectedRangeLabel} 독자 유입 채널 상위 10개
              </p>
            </div>
          </div>
          <ReferrerList referrers={data?.referrers ?? []} />
        </div>
      </div>
    </div>
  );
}
