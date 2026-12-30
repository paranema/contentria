'use client';

import { useTransition } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import {
  ArrowRight,
  BookOpen,
  Eye,
  FileText,
  Film,
  Loader2,
  ShieldCheck,
  TrendingUp,
  UserPlus,
  Users,
} from 'lucide-react';
import ReferrerList from '@/features/analytics/components/ReferrerList';
import TrafficChart, { TRAFFIC_SERIES } from '@/features/analytics/components/TrafficChart';
import UserAvatar from '@/app/_components/UserAvatar';
import { AdminOverviewView, AdminRange } from '../_api/admin';
import {
  accountStatusBadgeClass,
  formatAccountStatusLabel,
  formatAdminDate,
} from './adminFormatters';

interface AdminOverviewClientProps {
  overview: AdminOverviewView;
  range: AdminRange;
}

const RANGE_OPTIONS: { value: AdminRange; label: string }[] = [
  { value: '2weeks', label: '14일' },
  { value: '30days', label: '30일' },
  { value: '90days', label: '90일' },
];

export default function AdminOverviewClient({ overview, range }: AdminOverviewClientProps) {
  const router = useRouter();
  const [isPending, startTransition] = useTransition();

  const {
    members,
    publishing,
    traffic,
    trend,
    pageBreakdown = [],
    referrers = [],
    recentMembers,
    recentPosts,
  } = overview;
  const maxPageViews = Math.max(1, ...pageBreakdown.map((item) => item.periodViews));
  const selectedRangeLabel = RANGE_OPTIONS.find((o) => o.value === range)?.label ?? '14일';

  const handleRangeChange = (nextRange: AdminRange) => {
    if (nextRange === range) return;
    startTransition(() => {
      const href = nextRange === '2weeks' ? '/admin' : `/admin?range=${nextRange}`;
      router.replace(href, { scroll: false });
    });
  };

  return (
    <div className="space-y-6">
      {/* 페이지 헤더 */}
      <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-gray-900">플랫폼 현황</h1>
          <p className="mt-1 text-sm text-gray-500">
            Contentria 전체 회원, 개설 블로그, 발행 게시글 및 트래픽 지표를 한눈에 점검합니다.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <Link
            href="/admin/members"
            className="shadow-xs inline-flex items-center gap-1.5 rounded-xl border border-gray-200/80 bg-white px-3.5 py-2 text-xs font-semibold text-gray-700 transition-colors hover:bg-gray-50 hover:text-indigo-600"
          >
            <Users className="h-3.5 w-3.5 text-indigo-600" />
            <span>회원 관리</span>
          </Link>
          <Link
            href="/admin/posts"
            className="shadow-xs inline-flex items-center gap-1.5 rounded-xl border border-gray-200/80 bg-white px-3.5 py-2 text-xs font-semibold text-gray-700 transition-colors hover:bg-gray-50 hover:text-indigo-600"
          >
            <FileText className="h-3.5 w-3.5 text-indigo-600" />
            <span>콘텐츠 관리</span>
          </Link>
        </div>
      </div>

      {/* 핵심 지표 카드 4열 */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {/* 1. 회원 현황 */}
        <div className="rounded-2xl border border-gray-200/80 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-gray-500">활성 회원</span>
            <span className="flex h-8 w-8 items-center justify-center rounded-xl bg-indigo-50 text-indigo-600">
              <Users className="h-4 w-4" />
            </span>
          </div>
          <p className="mt-3 text-2xl font-bold tabular-nums text-gray-900">
            {members.activeAccounts.toLocaleString()}
            <span className="ml-1 text-sm font-medium text-gray-400">명</span>
          </p>
          <div className="mt-3 flex flex-wrap items-center gap-x-3 gap-y-1 border-t border-gray-100 pt-2.5 text-xs text-gray-500">
            <span className="inline-flex items-center gap-1 font-medium text-emerald-700">
              <UserPlus className="h-3 w-3" />
              최근 7일 +{members.newAccountsRecent.toLocaleString()}
            </span>
            <span>정지 {members.suspendedAccounts.toLocaleString()}</span>
            <span className="inline-flex items-center gap-1 text-slate-700">
              <ShieldCheck className="h-3 w-3 text-indigo-600" />
              관리자 {members.adminAccounts.toLocaleString()}
            </span>
          </div>
        </div>

        {/* 2. 블로그·게시글 현황 */}
        <div className="rounded-2xl border border-gray-200/80 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-gray-500">공개 발행 글</span>
            <span className="flex h-8 w-8 items-center justify-center rounded-xl bg-sky-50 text-sky-600">
              <BookOpen className="h-4 w-4" />
            </span>
          </div>
          <p className="mt-3 text-2xl font-bold tabular-nums text-gray-900">
            {publishing.publishedPosts.toLocaleString()}
            <span className="ml-1 text-sm font-medium text-gray-400">편</span>
          </p>
          <div className="mt-3 flex flex-wrap items-center gap-x-3 gap-y-1 border-t border-gray-100 pt-2.5 text-xs text-gray-500">
            <span className="font-medium text-indigo-600">
              오늘 발행 +{publishing.postsPublishedToday.toLocaleString()}
            </span>
            <span>개설 블로그 {publishing.totalBlogs.toLocaleString()}</span>
            <span>비공개 {publishing.privatePosts.toLocaleString()}</span>
          </div>
        </div>

        {/* 3. 오늘 플랫폼 트래픽 */}
        <div className="rounded-2xl border border-gray-200/80 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-gray-500">오늘 플랫폼 조회수</span>
            <span className="flex h-8 w-8 items-center justify-center rounded-xl bg-emerald-50 text-emerald-600">
              <Eye className="h-4 w-4" />
            </span>
          </div>
          <p className="mt-3 text-2xl font-bold tabular-nums text-gray-900">
            {traffic.todayViews.toLocaleString()}
            <span className="ml-1 text-sm font-medium text-gray-400">회</span>
          </p>
          <div className="mt-3 flex flex-wrap items-center gap-x-3 gap-y-1 border-t border-gray-100 pt-2.5 text-xs text-gray-500">
            <span>오늘 방문자 {traffic.todayVisitors.toLocaleString()}명</span>
            <span>어제 조회 {traffic.yesterdayViews.toLocaleString()}회</span>
          </div>
        </div>

        {/* 4. 누적 트래픽 */}
        <div className="rounded-2xl border border-gray-200/80 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-gray-500">누적 플랫폼 조회수</span>
            <span className="flex h-8 w-8 items-center justify-center rounded-xl bg-violet-50 text-violet-600">
              <TrendingUp className="h-4 w-4" />
            </span>
          </div>
          <p className="mt-3 text-2xl font-bold tabular-nums text-gray-900">
            {traffic.totalViews.toLocaleString()}
            <span className="ml-1 text-sm font-medium text-gray-400">회</span>
          </p>
          <div className="mt-3 flex flex-wrap items-center gap-x-3 gap-y-1 border-t border-gray-100 pt-2.5 text-xs text-gray-500">
            <span>누적 방문자 {traffic.totalVisitors.toLocaleString()}명</span>
            <span>어제 방문자 {traffic.yesterdayVisitors.toLocaleString()}명</span>
          </div>
        </div>
      </div>

      {/* 플랫폼 전체 일별 트래픽 추이 차트 */}
      <div className="rounded-2xl border border-gray-200/80 bg-white p-6 shadow-sm">
        <div className="mb-5 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex flex-wrap items-center gap-4">
            <div className="flex items-center gap-2">
              <h2 className="text-base font-bold text-gray-900">플랫폼 트래픽 추이</h2>
              {isPending && <Loader2 className="h-3.5 w-3.5 animate-spin text-indigo-500" />}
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
            aria-label="플랫폼 트래픽 조회 기간 선택"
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
                  onClick={() => handleRangeChange(option.value)}
                  className={`rounded-lg px-3 py-1 text-xs font-semibold transition-colors ${
                    active
                      ? 'shadow-xs bg-white text-gray-900'
                      : 'text-gray-500 hover:text-gray-900'
                  }`}
                >
                  {option.label}
                </button>
              );
            })}
          </div>
        </div>

        <TrafficChart data={trend} />
      </div>

      {/* 메뉴별 트래픽 분포 및 유입 경로 */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        {pageBreakdown.length > 0 && (
          <div className="rounded-2xl border border-gray-200/80 bg-white p-6 shadow-sm">
            <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
              <div>
                <h2 className="text-base font-bold text-gray-900">메뉴별 트래픽</h2>
                <p className="mt-0.5 text-xs text-gray-500">
                  홈·큐레이션·채용 및 개인 블로그의 최근 {selectedRangeLabel} 조회수·방문자
                  분포입니다.
                </p>
              </div>
              <span className="text-xs font-medium text-gray-400">
                최근 {selectedRangeLabel} 기준
              </span>
            </div>

            <div className="space-y-3">
              {pageBreakdown.map((item) => {
                const widthPct = Math.round((item.periodViews / maxPageViews) * 100);
                return (
                  <div key={item.pageKey} className="space-y-1">
                    <div className="flex items-center justify-between gap-2 text-xs">
                      <span className="font-semibold text-gray-800">{item.label}</span>
                      <div className="flex items-center gap-3 tabular-nums text-gray-500">
                        <span>오늘 {item.todayViews.toLocaleString()}회</span>
                        <span>
                          방문자{' '}
                          <strong className="font-semibold text-gray-800">
                            {item.periodVisitors.toLocaleString()}
                          </strong>
                          명
                        </span>
                        <span>
                          조회{' '}
                          <strong className="font-bold text-gray-900">
                            {item.periodViews.toLocaleString()}
                          </strong>
                          회
                        </span>
                      </div>
                    </div>
                    <div className="h-2 w-full overflow-hidden rounded-full bg-gray-100">
                      <div
                        style={{ width: `${item.periodViews > 0 ? Math.max(widthPct, 2) : 0}%` }}
                        className="h-full rounded-full bg-indigo-500/85 transition-all duration-300"
                      />
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        )}

        <div className="rounded-2xl border border-gray-200/80 bg-white p-6 shadow-sm">
          <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
            <div>
              <h2 className="text-base font-bold text-gray-900">유입 경로</h2>
              <p className="mt-0.5 text-xs text-gray-500">
                플랫폼 전체 최근 {selectedRangeLabel} 방문 유입 채널 상위 10개입니다.
              </p>
            </div>
            <span className="text-xs font-medium text-gray-400">
              최근 {selectedRangeLabel} 기준
            </span>
          </div>
          <ReferrerList referrers={referrers} />
        </div>
      </div>

      {/* 하단 2열: 최근 가입 회원 / 최근 발행 게시글 */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        {/* 최근 가입 회원 5명 */}
        <div className="rounded-2xl border border-gray-200/80 bg-white p-6 shadow-sm">
          <div className="mb-4 flex items-center justify-between gap-2">
            <div>
              <h2 className="text-base font-bold text-gray-900">최근 가입 회원</h2>
              <p className="mt-0.5 text-xs text-gray-500">가장 최근에 가입한 회원 5명</p>
            </div>
            <Link
              href="/admin/members"
              className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 transition-colors hover:text-indigo-700"
            >
              <span>전체 보기</span>
              <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </div>

          {recentMembers.length === 0 ? (
            <p className="py-10 text-center text-xs text-gray-400">아직 가입한 회원이 없습니다.</p>
          ) : (
            <ul className="divide-y divide-gray-100">
              {recentMembers.map((member) => {
                const isAdmin = member.roles.includes('ADMIN');
                const firstBlog = member.blogs[0];
                return (
                  <li
                    key={member.accountId}
                    className="flex items-center justify-between gap-3 py-3"
                  >
                    <div className="flex min-w-0 items-center gap-3">
                      <div className="relative h-9 w-9 shrink-0 overflow-hidden rounded-full border border-gray-200">
                        <UserAvatar
                          user={{
                            accountId: member.accountId,
                            email: member.email,
                            displayName: member.displayName,
                            pictureUrl: member.pictureUrl,
                          }}
                          size={36}
                        />
                      </div>
                      <div className="min-w-0">
                        <div className="flex items-center gap-1.5">
                          <span className="truncate text-sm font-semibold text-gray-900">
                            {member.displayName}
                          </span>
                          {isAdmin && (
                            <span className="shrink-0 rounded-md bg-slate-900 px-1.5 py-0.5 text-[10px] font-bold text-white">
                              ADMIN
                            </span>
                          )}
                          <span
                            className={`shrink-0 rounded-full px-2 py-0.5 text-[10px] font-semibold ${accountStatusBadgeClass(
                              member.status
                            )}`}
                          >
                            {formatAccountStatusLabel(member.status)}
                          </span>
                        </div>
                        <div className="mt-0.5 flex items-center gap-2 text-xs text-gray-500">
                          <span className="truncate">{member.email}</span>
                          {firstBlog && (
                            <Link
                              href={`/@${firstBlog.slug}`}
                              className="shrink-0 font-medium text-indigo-600 hover:underline"
                            >
                              @{firstBlog.slug}
                            </Link>
                          )}
                        </div>
                      </div>
                    </div>

                    <span className="shrink-0 text-xs tabular-nums text-gray-400">
                      {formatAdminDate(member.createdAt)}
                    </span>
                  </li>
                );
              })}
            </ul>
          )}
        </div>

        {/* 최근 발행 게시글 5편 */}
        <div className="rounded-2xl border border-gray-200/80 bg-white p-6 shadow-sm">
          <div className="mb-4 flex items-center justify-between gap-2">
            <div>
              <h2 className="text-base font-bold text-gray-900">최근 발행 게시글</h2>
              <p className="mt-0.5 text-xs text-gray-500">플랫폼에 새로 공개된 게시글 5편</p>
            </div>
            <Link
              href="/admin/posts"
              className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 transition-colors hover:text-indigo-700"
            >
              <span>전체 보기</span>
              <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </div>

          {recentPosts.length === 0 ? (
            <p className="py-10 text-center text-xs text-gray-400">
              아직 발행된 게시글이 없습니다.
            </p>
          ) : (
            <ul className="divide-y divide-gray-100">
              {recentPosts.map((post) => (
                <li key={post.postId} className="flex items-center justify-between gap-3 py-3">
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center gap-1.5">
                      <Link
                        href={`/@${post.blogSlug}/${encodeURIComponent(post.slug)}`}
                        className="truncate text-sm font-semibold text-gray-900 transition-colors hover:text-indigo-600"
                      >
                        {post.title}
                      </Link>
                      {post.hasVideo && (
                        <span
                          title="동영상 포함"
                          className="inline-flex shrink-0 items-center rounded-md bg-indigo-50 px-1.5 py-0.5 text-[10px] font-semibold text-indigo-700"
                        >
                          <Film className="mr-0.5 h-2.5 w-2.5" />
                          영상
                        </span>
                      )}
                    </div>
                    <div className="mt-0.5 flex items-center gap-2 text-xs text-gray-500">
                      <span className="truncate font-medium text-gray-700">
                        {post.authorDisplayName}
                      </span>
                      <span className="text-gray-300">·</span>
                      <Link
                        href={`/@${post.blogSlug}`}
                        className="truncate text-gray-500 hover:text-indigo-600 hover:underline"
                      >
                        @{post.blogSlug}
                      </Link>
                      <span className="text-gray-300">·</span>
                      <span className="shrink-0 tabular-nums">
                        {formatAdminDate(post.publishedAt ?? post.updatedAt)}
                      </span>
                    </div>
                  </div>

                  <span className="inline-flex shrink-0 items-center gap-1 rounded-lg bg-gray-50 px-2 py-1 text-xs font-semibold tabular-nums text-gray-600">
                    <Eye className="h-3 w-3 text-gray-400" />
                    {post.views.toLocaleString()}
                  </span>
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>
    </div>
  );
}
