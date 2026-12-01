'use client';

import { FormEvent, useState, useTransition } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import {
  Ban,
  CheckCircle2,
  Loader2,
  Lock,
  RotateCcw,
  Search,
  ShieldCheck,
  ShieldOff,
  Users,
  X,
} from 'lucide-react';
import UserAvatar from '@/app/_components/UserAvatar';
import CustomPagination from '@/shared/components/CustomPagination';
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
  AdminMemberListView,
  AdminMemberView,
  grantAdminAction,
  reinstateMemberAction,
  revokeAdminAction,
  suspendMemberAction,
} from '../../_api/admin';
import { adminErrorMessage } from '../../_components/adminErrorMessage';
import AdminFeedbackBanner, { AdminFeedback } from '../../_components/AdminFeedbackBanner';
import {
  accountStatusBadgeClass,
  formatAccountStatusLabel,
  formatAdminDate,
  formatProviderLabel,
} from '../../_components/adminFormatters';

type MemberActionKind = 'suspend' | 'reinstate' | 'grantAdmin' | 'revokeAdmin';

interface PendingAction {
  kind: MemberActionKind;
  member: AdminMemberView;
}

interface AdminMembersClientProps {
  memberPage: AdminMemberListView;
  currentAdminId: string;
  filters: {
    q: string;
    status: string;
    adminOnly: boolean;
  };
}

const STATUS_TABS = [
  { value: '', label: '전체' },
  { value: 'ACTIVE', label: '활성' },
  { value: 'SUSPENDED', label: '정지' },
  { value: 'DELETED', label: '탈퇴' },
] as const;

function buildMembersUrl(params: { q?: string; status?: string; adminOnly?: boolean }): string {
  const sp = new URLSearchParams();
  if (params.q?.trim()) sp.set('q', params.q.trim());
  if (params.status) sp.set('status', params.status);
  if (params.adminOnly) sp.set('adminOnly', 'true');
  const query = sp.toString();
  return query ? `/admin/members?${query}` : '/admin/members';
}

function getDialogMeta(action: PendingAction | null) {
  if (!action) return null;
  const { kind, member } = action;
  const targetLabel = `${member.displayName} (${member.email})`;

  switch (kind) {
    case 'suspend':
      return {
        title: '회원 계정을 정지하시겠습니까?',
        description: `${targetLabel} 계정이 정지 상태로 전환되며, 현재 로그인된 모든 리프레시 세션이 즉시 만료됩니다.`,
        confirmLabel: '계정 정지',
        destructive: true,
      };
    case 'reinstate':
      return {
        title: '계정 정지를 해제하시겠습니까?',
        description: `${targetLabel} 계정을 다시 활성 상태로 복구하여 로그인과 블로그 활동을 허용합니다.`,
        confirmLabel: '정지 해제',
        destructive: false,
      };
    case 'grantAdmin':
      return {
        title: '플랫폼 관리자로 지정하시겠습니까?',
        description: `${targetLabel} 계정에 ADMIN 역할이 추가됩니다. 기존 블로거 권한은 그대로 유지되며 플랫폼 운영 콘솔(/admin)에 접근할 수 있게 됩니다.`,
        confirmLabel: '관리자 지정',
        destructive: false,
      };
    case 'revokeAdmin':
      return {
        title: '관리자 권한을 해제하시겠습니까?',
        description: `${targetLabel} 계정에서 ADMIN 역할을 제거하고 일반 회원 권한만 남깁니다. 권한 변경을 즉시 반영하기 위해 활성 리프레시 세션이 모두 초기화됩니다.`,
        confirmLabel: '관리자 해제',
        destructive: true,
      };
  }
}

export default function AdminMembersClient({
  memberPage,
  currentAdminId,
  filters,
}: AdminMembersClientProps) {
  const router = useRouter();
  const [isNavPending, startNavTransition] = useTransition();
  const [isActionPending, startActionTransition] = useTransition();

  const [searchInput, setSearchInput] = useState(filters.q);
  const [pendingAction, setPendingAction] = useState<PendingAction | null>(null);
  const [feedback, setFeedback] = useState<AdminFeedback | null>(null);

  const navigateWithFilters = (next: { q?: string; status?: string; adminOnly?: boolean }) => {
    startNavTransition(() => {
      router.push(
        buildMembersUrl({
          q: next.q ?? filters.q,
          status: next.status ?? filters.status,
          adminOnly: next.adminOnly ?? filters.adminOnly,
        })
      );
    });
  };

  const handleSearchSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    navigateWithFilters({ q: searchInput });
  };

  const handleClearSearch = () => {
    setSearchInput('');
    navigateWithFilters({ q: '' });
  };

  const handleConfirmAction = () => {
    if (!pendingAction) return;
    const { kind, member } = pendingAction;

    startActionTransition(async () => {
      const result =
        kind === 'suspend'
          ? await suspendMemberAction(member.accountId)
          : kind === 'reinstate'
            ? await reinstateMemberAction(member.accountId)
            : kind === 'grantAdmin'
              ? await grantAdminAction(member.accountId)
              : await revokeAdminAction(member.accountId);

      setPendingAction(null);

      if (!result.success) {
        setFeedback({ type: 'error', message: adminErrorMessage(result.error) });
        return;
      }

      const successMessage =
        kind === 'suspend'
          ? `${member.displayName} 계정을 정지했습니다.`
          : kind === 'reinstate'
            ? `${member.displayName} 계정의 정지를 해제했습니다.`
            : kind === 'grantAdmin'
              ? `${member.displayName} 계정에 관리자 권한을 부여했습니다.`
              : `${member.displayName} 계정의 관리자 권한을 해제했습니다.`;

      setFeedback({ type: 'success', message: successMessage });
      router.refresh();
    });
  };

  const dialogMeta = getDialogMeta(pendingAction);
  const hasActiveFilters = Boolean(filters.q || filters.status || filters.adminOnly);

  return (
    <div className="space-y-6">
      {/* 상단 제목 영역 */}
      <div className="flex flex-col gap-2 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-gray-900">회원 관리</h1>
          <p className="mt-1 text-sm text-gray-500">
            플랫폼 회원의 계정 상태를 점검하고 운영진 관리자 권한을 지정하거나 해제합니다.
          </p>
        </div>

        <span className="text-xs font-medium text-gray-500">
          조회 결과{' '}
          <strong className="font-bold tabular-nums text-gray-900">
            {memberPage.totalItems.toLocaleString()}
          </strong>
          명
        </span>
      </div>

      <AdminFeedbackBanner feedback={feedback} onDismiss={() => setFeedback(null)} />

      {/* 검색 및 필터 바 */}
      <div className="rounded-2xl border border-gray-200/80 bg-white p-4 shadow-sm">
        <div className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
          <div className="flex flex-wrap items-center gap-2">
            <div
              role="tablist"
              aria-label="계정 상태 필터"
              className="flex items-center gap-1 rounded-xl bg-gray-100 p-1"
            >
              {STATUS_TABS.map((tab) => {
                const active = filters.status === tab.value;
                return (
                  <button
                    key={tab.value || 'ALL'}
                    type="button"
                    role="tab"
                    aria-selected={active}
                    onClick={() => navigateWithFilters({ status: tab.value })}
                    className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition-colors ${
                      active
                        ? 'shadow-xs bg-white text-gray-900'
                        : 'text-gray-500 hover:text-gray-900'
                    }`}
                  >
                    {tab.label}
                  </button>
                );
              })}
            </div>

            <button
              type="button"
              aria-pressed={filters.adminOnly}
              onClick={() => navigateWithFilters({ adminOnly: !filters.adminOnly })}
              className={`inline-flex items-center gap-1.5 rounded-xl border px-3 py-1.5 text-xs font-semibold transition-colors ${
                filters.adminOnly
                  ? 'border-slate-900 bg-slate-900 text-white'
                  : 'border-gray-200 bg-white text-gray-600 hover:bg-gray-50 hover:text-gray-900'
              }`}
            >
              <ShieldCheck className="h-3.5 w-3.5" />
              <span>관리자만 보기</span>
            </button>
          </div>

          <form onSubmit={handleSearchSubmit} className="flex w-full items-center gap-2 lg:w-80">
            <div className="relative flex-1">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-gray-400" />
              <input
                type="search"
                value={searchInput}
                onChange={(e) => setSearchInput(e.target.value)}
                placeholder="이메일 또는 표시 이름 검색"
                aria-label="회원 이메일 또는 표시 이름 검색"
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

      {/* 회원 목록 테이블 */}
      {memberPage.items.length === 0 ? (
        <div className="flex flex-col items-center justify-center rounded-2xl border border-dashed border-gray-200 bg-white px-6 py-16 text-center">
          <div className="mb-3 flex h-11 w-11 items-center justify-center rounded-full bg-slate-100 text-slate-600">
            <Users className="h-5 w-5" />
          </div>
          <h2 className="text-base font-semibold text-gray-900">조건에 맞는 회원이 없습니다</h2>
          <p className="mt-1 max-w-sm break-keep text-xs text-gray-500">
            검색어 또는 상태 필터를 변경해 다시 조회해 보세요.
          </p>
          {hasActiveFilters && (
            <Button
              type="button"
              variant="outline"
              size="sm"
              className="mt-4"
              onClick={() => {
                setSearchInput('');
                startNavTransition(() => router.push('/admin/members'));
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
            <table className="w-full min-w-[780px] border-collapse text-left text-sm">
              <thead>
                <tr className="border-b border-gray-100 bg-gray-50/70 text-xs font-semibold text-gray-500">
                  <th className="px-5 py-3.5">회원 정보</th>
                  <th className="px-4 py-3.5">권한·상태</th>
                  <th className="px-4 py-3.5">가입 수단</th>
                  <th className="px-4 py-3.5">운영 블로그</th>
                  <th className="px-4 py-3.5">가입일</th>
                  <th className="px-5 py-3.5 text-right">관리 작업</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {memberPage.items.map((member) => {
                  const isSelf = member.accountId === currentAdminId;
                  const isAdmin = member.roles.includes('ADMIN');
                  const isDeleted = member.status === 'DELETED';
                  const isSuspended = member.status === 'SUSPENDED';
                  const isActive = member.status === 'ACTIVE';
                  const isProtected = isSelf || member.seedAdmin || isDeleted;

                  return (
                    <tr key={member.accountId} className="transition-colors hover:bg-gray-50/60">
                      {/* 회원 정보 */}
                      <td className="px-5 py-4">
                        <div className="flex items-center gap-3">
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
                              <span className="truncate font-semibold text-gray-900">
                                {member.displayName}
                              </span>
                              {isSelf && (
                                <span className="shrink-0 rounded-md bg-indigo-50 px-1.5 py-0.5 text-[10px] font-bold text-indigo-700">
                                  나
                                </span>
                              )}
                            </div>
                            <p className="truncate text-xs text-gray-500">{member.email}</p>
                          </div>
                        </div>
                      </td>

                      {/* 권한·상태 */}
                      <td className="px-4 py-4">
                        <div className="flex flex-wrap items-center gap-1.5">
                          <span
                            className={`inline-flex items-center rounded-full px-2 py-0.5 text-[11px] font-semibold ${accountStatusBadgeClass(
                              member.status
                            )}`}
                          >
                            {formatAccountStatusLabel(member.status)}
                          </span>

                          {member.seedAdmin ? (
                            <span className="inline-flex items-center gap-1 rounded-md bg-slate-900 px-2 py-0.5 text-[11px] font-bold text-white">
                              <ShieldCheck className="h-3 w-3 text-indigo-300" />
                              최고 관리자
                            </span>
                          ) : isAdmin ? (
                            <span className="inline-flex items-center gap-1 rounded-md bg-indigo-600 px-2 py-0.5 text-[11px] font-bold text-white">
                              <ShieldCheck className="h-3 w-3" />
                              관리자
                            </span>
                          ) : (
                            <span className="inline-flex items-center rounded-md bg-gray-100 px-2 py-0.5 text-[11px] font-medium text-gray-600">
                              일반 회원
                            </span>
                          )}
                        </div>
                      </td>

                      {/* 가입 수단 */}
                      <td className="px-4 py-4">
                        <div className="flex flex-wrap gap-1">
                          {member.providers.length === 0 ? (
                            <span className="text-xs text-gray-400">-</span>
                          ) : (
                            member.providers.map((provider) => (
                              <span
                                key={provider}
                                className="rounded-md border border-gray-200 bg-gray-50 px-2 py-0.5 text-[11px] font-medium text-gray-600"
                              >
                                {formatProviderLabel(provider)}
                              </span>
                            ))
                          )}
                        </div>
                      </td>

                      {/* 운영 블로그 */}
                      <td className="px-4 py-4">
                        {member.blogs.length === 0 ? (
                          <span className="text-xs text-gray-400">미개설</span>
                        ) : (
                          <div className="flex flex-wrap gap-1.5">
                            {member.blogs.map((blog) => (
                              <Link
                                key={blog.blogId}
                                href={`/@${blog.slug}`}
                                title={blog.title}
                                className="inline-flex max-w-[150px] truncate rounded-lg bg-indigo-50/70 px-2 py-0.5 text-xs font-medium text-indigo-700 transition-colors hover:bg-indigo-100"
                              >
                                @{blog.slug}
                              </Link>
                            ))}
                          </div>
                        )}
                      </td>

                      {/* 가입일 */}
                      <td className="whitespace-nowrap px-4 py-4 text-xs tabular-nums text-gray-500">
                        {formatAdminDate(member.createdAt)}
                      </td>

                      {/* 관리 작업 */}
                      <td className="whitespace-nowrap px-5 py-4 text-right">
                        {isProtected ? (
                          <span className="inline-flex items-center gap-1 rounded-lg bg-gray-100 px-2.5 py-1 text-[11px] font-medium text-gray-500">
                            <Lock className="h-3 w-3" />
                            {member.seedAdmin ? '최고 관리자' : isSelf ? '본인 계정' : '탈퇴 계정'}
                          </span>
                        ) : (
                          <div className="inline-flex items-center justify-end gap-1.5">
                            {isActive && !isAdmin && (
                              <Button
                                type="button"
                                variant="outline"
                                size="sm"
                                className="h-8 px-2.5 text-xs font-semibold text-indigo-700 hover:bg-indigo-50 hover:text-indigo-800"
                                onClick={() => setPendingAction({ kind: 'grantAdmin', member })}
                              >
                                <ShieldCheck className="h-3.5 w-3.5" />
                                관리자 지정
                              </Button>
                            )}

                            {isAdmin && (
                              <Button
                                type="button"
                                variant="outline"
                                size="sm"
                                className="h-8 px-2.5 text-xs font-semibold text-slate-700 hover:bg-slate-100"
                                onClick={() => setPendingAction({ kind: 'revokeAdmin', member })}
                              >
                                <ShieldOff className="h-3.5 w-3.5" />
                                관리자 해제
                              </Button>
                            )}

                            {isActive && (
                              <Button
                                type="button"
                                variant="outline"
                                size="sm"
                                className="h-8 border-red-200 px-2.5 text-xs font-semibold text-red-600 hover:bg-red-50 hover:text-red-700"
                                onClick={() => setPendingAction({ kind: 'suspend', member })}
                              >
                                <Ban className="h-3.5 w-3.5" />
                                정지
                              </Button>
                            )}

                            {isSuspended && (
                              <Button
                                type="button"
                                variant="outline"
                                size="sm"
                                className="h-8 border-emerald-200 px-2.5 text-xs font-semibold text-emerald-700 hover:bg-emerald-50 hover:text-emerald-800"
                                onClick={() => setPendingAction({ kind: 'reinstate', member })}
                              >
                                <CheckCircle2 className="h-3.5 w-3.5" />
                                정지 해제
                              </Button>
                            )}
                          </div>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {memberPage.totalPages > 1 && (
        <div className="pt-2">
          <CustomPagination totalPages={memberPage.totalPages} />
        </div>
      )}

      {/* 상태·권한 변경 확인 모달 */}
      <Dialog
        open={Boolean(pendingAction)}
        onOpenChange={(open) => {
          if (!open && !isActionPending) setPendingAction(null);
        }}
      >
        <DialogContent className="max-w-md">
          <DialogHeader>
            <DialogTitle>{dialogMeta?.title}</DialogTitle>
            <DialogDescription className="pt-1 leading-relaxed">
              {dialogMeta?.description}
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
              variant={dialogMeta?.destructive ? 'destructive' : 'default'}
              className={
                dialogMeta?.destructive ? undefined : 'bg-indigo-600 text-white hover:bg-indigo-700'
              }
              disabled={isActionPending}
              onClick={handleConfirmAction}
            >
              {isActionPending && <Loader2 className="h-4 w-4 animate-spin" />}
              {dialogMeta?.confirmLabel}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
