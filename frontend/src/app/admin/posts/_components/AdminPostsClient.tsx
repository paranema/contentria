'use client';

import { FormEvent, useState, useTransition } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import {
  BookOpen,
  ExternalLink,
  Eye,
  EyeOff,
  FileText,
  Film,
  Globe,
  Loader2,
  RotateCcw,
  Search,
  ShieldCheck,
  X,
} from 'lucide-react';
import CustomPagination from '@/shared/components/CustomPagination';
import { formatPostSummary } from '@/features/publishing/markdown/summary';
import { Button } from '@/shared/ui/button';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/shared/ui/dialog';
import {
  AdminBlogListView,
  adminHidePostAction,
  AdminPostListView,
  AdminPostView,
  adminRepublishPostAction,
} from '../../_api/admin';
import { adminErrorMessage } from '../../_components/adminErrorMessage';
import AdminFeedbackBanner, { AdminFeedback } from '../../_components/AdminFeedbackBanner';
import {
  accountStatusBadgeClass,
  formatAccountStatusLabel,
  formatAdminDate,
} from '../../_components/adminFormatters';

export type ContentAdminTab = 'posts' | 'blogs';

interface PendingPostAction {
  kind: 'hide' | 'republish';
  post: AdminPostView;
}

interface AdminPostsClientProps {
  tab: ContentAdminTab;
  postPage: AdminPostListView | null;
  blogPage: AdminBlogListView | null;
  filters: {
    q: string;
    status: string;
  };
}

const POST_STATUS_TABS = [
  { value: '', label: '전체' },
  { value: 'PUBLISHED', label: '발행됨' },
  { value: 'PRIVATE', label: '비공개' },
] as const;

function buildContentUrl(params: { tab: ContentAdminTab; q?: string; status?: string }): string {
  const sp = new URLSearchParams();
  if (params.tab === 'blogs') sp.set('tab', 'blogs');
  if (params.q?.trim()) sp.set('q', params.q.trim());
  if (params.tab === 'posts' && params.status) sp.set('status', params.status);
  const query = sp.toString();
  return query ? `/admin/posts?${query}` : '/admin/posts';
}

export default function AdminPostsClient({
  tab,
  postPage,
  blogPage,
  filters,
}: AdminPostsClientProps) {
  const router = useRouter();
  const [isNavPending, startNavTransition] = useTransition();
  const [isActionPending, startActionTransition] = useTransition();

  const [searchInput, setSearchInput] = useState(filters.q);
  const [pendingAction, setPendingAction] = useState<PendingPostAction | null>(null);
  const [feedback, setFeedback] = useState<AdminFeedback | null>(null);

  const navigate = (next: { tab?: ContentAdminTab; q?: string; status?: string }) => {
    const targetTab = next.tab ?? tab;
    startNavTransition(() => {
      router.push(
        buildContentUrl({
          tab: targetTab,
          q: next.q ?? filters.q,
          status: targetTab === 'posts' ? (next.status ?? filters.status) : '',
        })
      );
    });
  };

  const handleTabSwitch = (nextTab: ContentAdminTab) => {
    if (nextTab === tab) return;
    setSearchInput('');
    setFeedback(null);
    startNavTransition(() => {
      router.push(buildContentUrl({ tab: nextTab, q: '', status: '' }));
    });
  };

  const handleSearchSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    navigate({ q: searchInput });
  };

  const handleClearSearch = () => {
    setSearchInput('');
    navigate({ q: '' });
  };

  const handleConfirmPostAction = () => {
    if (!pendingAction) return;
    const { kind, post } = pendingAction;

    startActionTransition(async () => {
      const result =
        kind === 'hide'
          ? await adminHidePostAction(post.postId)
          : await adminRepublishPostAction(post.postId);

      setPendingAction(null);

      if (!result.success) {
        setFeedback({ type: 'error', message: adminErrorMessage(result.error) });
        return;
      }

      setFeedback({
        type: 'success',
        message:
          kind === 'hide'
            ? `"${post.title}" 게시글을 비공개 상태로 전환했습니다.`
            : `"${post.title}" 게시글을 다시 공개 상태로 전환했습니다.`,
      });
      router.refresh();
    });
  };

  const totalItems = tab === 'posts' ? (postPage?.totalItems ?? 0) : (blogPage?.totalItems ?? 0);
  const totalPages = tab === 'posts' ? (postPage?.totalPages ?? 0) : (blogPage?.totalPages ?? 0);
  const hasActiveFilters = Boolean(filters.q || (tab === 'posts' && filters.status));

  return (
    <div className="space-y-6">
      {/* 상단 제목 및 탭 전환 */}
      <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-gray-900">콘텐츠 관리</h1>
          <p className="mt-1 text-sm text-gray-500">
            플랫폼에 개설된 블로그와 발행 게시글을 조회하고 운영 정책 위반 글을 비공개 조치합니다.
          </p>
        </div>

        <div
          role="tablist"
          aria-label="콘텐츠 관리 구분"
          className="shadow-2xs flex w-fit items-center gap-1 rounded-xl border border-gray-200/80 bg-white p-1"
        >
          <button
            type="button"
            role="tab"
            aria-selected={tab === 'posts'}
            onClick={() => handleTabSwitch('posts')}
            className={`inline-flex items-center gap-1.5 rounded-lg px-3.5 py-1.5 text-xs font-semibold transition-colors ${
              tab === 'posts'
                ? 'shadow-xs bg-slate-900 text-white'
                : 'text-gray-600 hover:bg-gray-50 hover:text-gray-900'
            }`}
          >
            <FileText className="h-3.5 w-3.5" />
            <span>게시글 관리</span>
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={tab === 'blogs'}
            onClick={() => handleTabSwitch('blogs')}
            className={`inline-flex items-center gap-1.5 rounded-lg px-3.5 py-1.5 text-xs font-semibold transition-colors ${
              tab === 'blogs'
                ? 'shadow-xs bg-slate-900 text-white'
                : 'text-gray-600 hover:bg-gray-50 hover:text-gray-900'
            }`}
          >
            <BookOpen className="h-3.5 w-3.5" />
            <span>블로그 목록</span>
          </button>
        </div>
      </div>

      {/* 미발행 원고 프라이버시 안내 */}
      {tab === 'posts' && (
        <div className="shadow-2xs flex items-start gap-2.5 rounded-2xl border border-slate-200/80 bg-white px-4 py-3 text-xs text-gray-600">
          <ShieldCheck className="mt-0.5 h-4 w-4 shrink-0 text-indigo-600" />
          <p className="leading-relaxed">
            작성자의 창작 프라이버시 보호를 위해 아직 발행되지 않은{' '}
            <strong className="font-semibold text-gray-800">임시저장(DRAFT) 원고</strong>는 관리자
            콘솔에서도 조회되지 않으며, 발행되었거나 비공개로 전환된 게시글만 표시됩니다.
          </p>
        </div>
      )}

      <AdminFeedbackBanner feedback={feedback} onDismiss={() => setFeedback(null)} />

      {/* 필터·검색 바 */}
      <div className="rounded-2xl border border-gray-200/80 bg-white p-4 shadow-sm">
        <div className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
          <div className="flex flex-wrap items-center gap-3">
            {tab === 'posts' ? (
              <div
                role="tablist"
                aria-label="게시글 공개 상태 필터"
                className="flex items-center gap-1 rounded-xl bg-gray-100 p-1"
              >
                {POST_STATUS_TABS.map((item) => {
                  const active = filters.status === item.value;
                  return (
                    <button
                      key={item.value || 'ALL'}
                      type="button"
                      role="tab"
                      aria-selected={active}
                      onClick={() => navigate({ status: item.value })}
                      className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition-colors ${
                        active
                          ? 'shadow-xs bg-white text-gray-900'
                          : 'text-gray-500 hover:text-gray-900'
                      }`}
                    >
                      {item.label}
                    </button>
                  );
                })}
              </div>
            ) : (
              <span className="px-1 text-xs font-medium text-gray-500">
                개설된 전체 블로그를 최신순으로 표시합니다.
              </span>
            )}

            <span className="text-xs font-medium text-gray-500">
              총{' '}
              <strong className="font-bold tabular-nums text-gray-900">
                {totalItems.toLocaleString()}
              </strong>
              {tab === 'posts' ? '편' : '개'}
            </span>
          </div>

          <form onSubmit={handleSearchSubmit} className="flex w-full items-center gap-2 lg:w-80">
            <div className="relative flex-1">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-gray-400" />
              <input
                type="search"
                value={searchInput}
                onChange={(e) => setSearchInput(e.target.value)}
                placeholder={
                  tab === 'posts' ? '제목·요약·블로그 슬러그 검색' : '블로그 제목·슬러그·소개 검색'
                }
                aria-label={tab === 'posts' ? '게시글 검색' : '블로그 검색'}
                className="h-9 w-full rounded-xl border border-gray-200 bg-gray-50/70 pl-9 pr-8 text-xs text-gray-900 transition-colors placeholder:text-gray-400 focus:border-indigo-500 focus:bg-white focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
              />
              {searchInput && (
                <button
                  type="button"
                  onClick={handleClearSearch}
                  aria-label="검색어 지우기"
                  className="absolute right-2.5 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600"
                >
                  <X className="h-3.5 w-3.5" />
                </button>
              )}
            </div>
            <Button type="submit" size="sm" variant="outline" disabled={isNavPending}>
              {isNavPending ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : '검색'}
            </Button>
          </form>
        </div>
      </div>

      {/* 본문 목록 */}
      {tab === 'posts' && postPage ? (
        postPage.items.length === 0 ? (
          <div className="flex flex-col items-center justify-center rounded-2xl border border-dashed border-gray-200 bg-white px-6 py-16 text-center">
            <div className="mb-3 flex h-11 w-11 items-center justify-center rounded-full bg-slate-100 text-slate-600">
              <FileText className="h-5 w-5" />
            </div>
            <h2 className="text-base font-semibold text-gray-900">조건에 맞는 게시글이 없습니다</h2>
            <p className="mt-1 max-w-sm break-keep text-xs text-gray-500">
              검색어 또는 공개 상태 필터를 변경해 다시 조회해 보세요.
            </p>
            {hasActiveFilters && (
              <Button
                type="button"
                variant="outline"
                size="sm"
                className="mt-4"
                onClick={() => {
                  setSearchInput('');
                  startNavTransition(() => router.push('/admin/posts'));
                }}
              >
                <RotateCcw className="h-3.5 w-3.5" />
                필터 초기화
              </Button>
            )}
          </div>
        ) : (
          <div className="overflow-hidden rounded-2xl border border-gray-200/80 bg-white shadow-sm">
            <div className="overflow-x-auto">
              <table className="w-full min-w-[820px] border-collapse text-left text-sm">
                <thead>
                  <tr className="border-b border-gray-100 bg-gray-50/70 text-xs font-semibold text-gray-500">
                    <th className="px-5 py-3.5">게시글</th>
                    <th className="px-4 py-3.5">블로그 · 작성자</th>
                    <th className="px-4 py-3.5">상태</th>
                    <th className="px-4 py-3.5 text-right">조회수</th>
                    <th className="px-4 py-3.5">발행·수정일</th>
                    <th className="px-5 py-3.5 text-right">관리 작업</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {postPage.items.map((post) => {
                    const isPublished = post.status === 'PUBLISHED';
                    const postUrl = `/@${post.blogSlug}/${encodeURIComponent(post.slug)}`;

                    return (
                      <tr key={post.postId} className="transition-colors hover:bg-gray-50/60">
                        {/* 게시글 제목 + 요약 */}
                        <td className="max-w-xs px-5 py-4">
                          <div className="flex items-center gap-1.5">
                            {isPublished ? (
                              <Link
                                href={postUrl}
                                target="_blank"
                                rel="noopener noreferrer"
                                className="inline-flex min-w-0 items-center gap-1 font-semibold text-gray-900 transition-colors hover:text-indigo-600"
                              >
                                <span className="truncate">{post.title}</span>
                                <ExternalLink className="h-3 w-3 shrink-0 text-gray-400" />
                              </Link>
                            ) : (
                              <span className="truncate font-semibold text-gray-800">
                                {post.title}
                              </span>
                            )}
                            {post.hasVideo && (
                              <span className="inline-flex shrink-0 items-center rounded-md bg-indigo-50 px-1.5 py-0.5 text-[10px] font-semibold text-indigo-700">
                                <Film className="mr-0.5 h-2.5 w-2.5" />
                                영상
                              </span>
                            )}
                          </div>
                          {formatPostSummary(post.summary) && (
                            <p className="mt-0.5 line-clamp-1 text-xs text-gray-500">
                              {formatPostSummary(post.summary)}
                            </p>
                          )}
                        </td>

                        {/* 블로그 · 작성자 */}
                        <td className="px-4 py-4">
                          <p className="text-xs font-semibold text-gray-900">
                            {post.authorDisplayName}
                          </p>
                          <Link
                            href={`/@${post.blogSlug}`}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="mt-0.5 inline-block text-xs text-indigo-600 hover:underline"
                          >
                            @{post.blogSlug}
                          </Link>
                        </td>

                        {/* 상태 */}
                        <td className="whitespace-nowrap px-4 py-4">
                          {isPublished ? (
                            <span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 px-2.5 py-0.5 text-[11px] font-semibold text-emerald-700 ring-1 ring-inset ring-emerald-600/20">
                              <Globe className="h-3 w-3" />
                              발행됨
                            </span>
                          ) : post.hiddenByAdmin ? (
                            <span className="inline-flex items-center gap-1 rounded-full bg-red-50 px-2.5 py-0.5 text-[11px] font-semibold text-red-700 ring-1 ring-inset ring-red-600/20">
                              <EyeOff className="h-3 w-3" />
                              관리자 비공개
                            </span>
                          ) : (
                            <span className="inline-flex items-center gap-1 rounded-full bg-gray-100 px-2.5 py-0.5 text-[11px] font-semibold text-gray-600 ring-1 ring-inset ring-gray-300/70">
                              <EyeOff className="h-3 w-3" />
                              비공개
                            </span>
                          )}
                        </td>

                        {/* 조회수 */}
                        <td className="whitespace-nowrap px-4 py-4 text-right text-xs font-semibold tabular-nums text-gray-700">
                          <span className="inline-flex items-center justify-end gap-1">
                            <Eye className="h-3.5 w-3.5 text-gray-400" />
                            {post.views.toLocaleString()}
                          </span>
                        </td>

                        {/* 발행·수정일 */}
                        <td className="whitespace-nowrap px-4 py-4 text-xs tabular-nums text-gray-500">
                          {formatAdminDate(post.publishedAt ?? post.updatedAt)}
                        </td>

                        {/* 관리 작업 */}
                        <td className="whitespace-nowrap px-5 py-4 text-right">
                          {isPublished ? (
                            <Button
                              type="button"
                              variant="outline"
                              size="sm"
                              className="h-8 border-amber-200 px-2.5 text-xs font-semibold text-amber-800 hover:bg-amber-50"
                              onClick={() => setPendingAction({ kind: 'hide', post })}
                            >
                              <EyeOff className="h-3.5 w-3.5" />
                              비공개 전환
                            </Button>
                          ) : (
                            <Button
                              type="button"
                              variant="outline"
                              size="sm"
                              className="h-8 border-emerald-200 px-2.5 text-xs font-semibold text-emerald-700 hover:bg-emerald-50"
                              onClick={() => setPendingAction({ kind: 'republish', post })}
                            >
                              <Globe className="h-3.5 w-3.5" />
                              다시 공개
                            </Button>
                          )}
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          </div>
        )
      ) : null}

      {tab === 'blogs' && blogPage ? (
        blogPage.items.length === 0 ? (
          <div className="flex flex-col items-center justify-center rounded-2xl border border-dashed border-gray-200 bg-white px-6 py-16 text-center">
            <div className="mb-3 flex h-11 w-11 items-center justify-center rounded-full bg-slate-100 text-slate-600">
              <BookOpen className="h-5 w-5" />
            </div>
            <h2 className="text-base font-semibold text-gray-900">조건에 맞는 블로그가 없습니다</h2>
            <p className="mt-1 max-w-sm break-keep text-xs text-gray-500">
              다른 키워드로 블로그 제목이나 슬러그를 검색해 보세요.
            </p>
            {hasActiveFilters && (
              <Button
                type="button"
                variant="outline"
                size="sm"
                className="mt-4"
                onClick={() => {
                  setSearchInput('');
                  startNavTransition(() => router.push('/admin/posts?tab=blogs'));
                }}
              >
                <RotateCcw className="h-3.5 w-3.5" />
                검색 초기화
              </Button>
            )}
          </div>
        ) : (
          <div className="overflow-hidden rounded-2xl border border-gray-200/80 bg-white shadow-sm">
            <div className="overflow-x-auto">
              <table className="w-full min-w-[760px] border-collapse text-left text-sm">
                <thead>
                  <tr className="border-b border-gray-100 bg-gray-50/70 text-xs font-semibold text-gray-500">
                    <th className="px-5 py-3.5">블로그</th>
                    <th className="px-4 py-3.5">소유자</th>
                    <th className="px-4 py-3.5 text-right">공개 글</th>
                    <th className="px-4 py-3.5 text-right">비공개 글</th>
                    <th className="px-5 py-3.5 text-right">개설일</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {blogPage.items.map((blog) => (
                    <tr key={blog.blogId} className="transition-colors hover:bg-gray-50/60">
                      <td className="max-w-xs px-5 py-4">
                        <div className="flex items-center gap-2">
                          <Link
                            href={`/@${blog.slug}`}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="inline-flex items-center gap-1 font-semibold text-gray-900 transition-colors hover:text-indigo-600"
                          >
                            <span className="truncate">{blog.title}</span>
                            <ExternalLink className="h-3 w-3 shrink-0 text-gray-400" />
                          </Link>
                          <span className="shrink-0 rounded-md bg-indigo-50 px-1.5 py-0.5 text-[11px] font-medium text-indigo-700">
                            @{blog.slug}
                          </span>
                        </div>
                        {blog.description && (
                          <p className="mt-0.5 line-clamp-1 text-xs text-gray-500">
                            {blog.description}
                          </p>
                        )}
                      </td>

                      <td className="px-4 py-4">
                        <div className="flex items-center gap-1.5">
                          <span className="text-xs font-semibold text-gray-900">
                            {blog.ownerDisplayName}
                          </span>
                          <span
                            className={`rounded-full px-2 py-0.5 text-[10px] font-semibold ${accountStatusBadgeClass(
                              blog.ownerStatus
                            )}`}
                          >
                            {formatAccountStatusLabel(blog.ownerStatus)}
                          </span>
                        </div>
                        <p className="mt-0.5 text-xs text-gray-500">{blog.ownerEmail}</p>
                      </td>

                      <td className="whitespace-nowrap px-4 py-4 text-right text-xs font-semibold tabular-nums text-gray-900">
                        {blog.publishedPostCount.toLocaleString()}편
                      </td>

                      <td className="whitespace-nowrap px-4 py-4 text-right text-xs tabular-nums text-gray-500">
                        {blog.privatePostCount.toLocaleString()}편
                      </td>

                      <td className="whitespace-nowrap px-5 py-4 text-right text-xs tabular-nums text-gray-500">
                        {formatAdminDate(blog.createdAt)}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )
      ) : null}

      {totalPages > 1 && (
        <div className="pt-2">
          <CustomPagination totalPages={totalPages} />
        </div>
      )}

      {/* 게시글 상태 전환 확인 모달 */}
      <Dialog
        open={Boolean(pendingAction)}
        onOpenChange={(open) => {
          if (!open && !isActionPending) setPendingAction(null);
        }}
      >
        <DialogContent className="max-w-md">
          <DialogHeader>
            <DialogTitle>
              {pendingAction?.kind === 'hide'
                ? '게시글을 비공개로 전환하시겠습니까?'
                : '비공개 게시글을 다시 공개하시겠습니까?'}
            </DialogTitle>
            <DialogDescription className="pt-1 leading-relaxed">
              {pendingAction?.kind === 'hide'
                ? `"${pendingAction.post.title}" 게시글이 즉시 비공개 상태로 전환되어 홈 피드와 공개 블로그에서 숨겨지며, 작성자가 임의로 다시 공개할 수 없도록 제한됩니다.`
                : `"${pendingAction?.post.title}" 게시글이 다시 공개 상태로 복원되어 블로그와 피드에 노출되며, 관리자 비공개 제한도 함께 해제됩니다.`}
            </DialogDescription>
          </DialogHeader>

          <DialogFooter className="pt-2">
            <Button
              type="button"
              variant="outline"
              disabled={isActionPending}
              onClick={() => setPendingAction(null)}
            >
              취소
            </Button>
            <Button
              type="button"
              variant={pendingAction?.kind === 'hide' ? 'destructive' : 'default'}
              className={
                pendingAction?.kind === 'hide'
                  ? undefined
                  : 'bg-indigo-600 text-white hover:bg-indigo-700'
              }
              disabled={isActionPending}
              onClick={handleConfirmPostAction}
            >
              {isActionPending && <Loader2 className="h-4 w-4 animate-spin" />}
              {pendingAction?.kind === 'hide' ? '비공개 전환' : '다시 공개'}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
