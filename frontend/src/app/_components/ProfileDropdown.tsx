'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import Link from 'next/link';
import { usePathname, useRouter } from 'next/navigation';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import {
  BookOpen,
  Coffee,
  FileText,
  LayoutDashboard,
  LogOut,
  Settings,
  ShieldCheck,
  Sparkles,
} from 'lucide-react';

import UserAvatar from './UserAvatar';
import { logoutAction } from '@/features/member/api/auth';
import { memberKeys } from '@/features/member/hooks/keys';
import { MyProfile } from '@/features/member/types';
import { getActiveBlogOrNull } from '@/features/publishing/api/blogs';
import { PATHS } from '@/shared/constants/paths';
import { isProtectedPathname } from '@/shared/lib/authRedirect';
import { showToast } from '@/shared/lib/toast';

interface ProfileDropdownProps {
  user: MyProfile;
  /** 이미 소유 블로그 슬러그를 알고 있는 헤더(대시보드 등)에서 전달하는 선택적 값입니다. */
  blogSlug?: string | null;
}

const ACTIVE_BLOG_QUERY_PREFIX = ['publishing', 'active-blog'] as const;

/**
 * 대시보드·홈·공개 블로그 헤더에서 공통으로 사용하는 프로필 아바타 트리거 및 드롭다운 팝오버입니다.
 * 블로그 보유 여부에 맞춰 '내 공간' 진입 경로를 자연스럽게 분기합니다.
 */
export default function ProfileDropdown({ user, blogSlug }: ProfileDropdownProps) {
  const router = useRouter();
  const pathname = usePathname();
  const queryClient = useQueryClient();
  const containerRef = useRef<HTMLDivElement>(null);

  const [isOpen, setIsOpen] = useState(false);

  // 팝오버를 열기 전 마운트 시점에 미리 조회·캐싱해 클릭 시 '내 블로그' 행이 늦게 뜨며 높이가 변하는 현상을 방지합니다.
  // 일시적 조회 실패 시 null로 덮어쓰면 기존 캐시가 사라지고 '블로그 개설하기'로 오판하므로 에러를 그대로 유지합니다.
  const {
    data: fetchedSlug,
    isPending: isBlogPending,
    isError: isBlogError,
    refetch: refetchActiveBlog,
  } = useQuery<string | null>({
    queryKey: [...ACTIVE_BLOG_QUERY_PREFIX, user.accountId],
    queryFn: async () => {
      const { activeBlog } = await getActiveBlogOrNull();
      return activeBlog?.slug ?? null;
    },
    enabled: blogSlug === undefined,
    staleTime: 5 * 60 * 1000,
    retry: 1,
    refetchOnWindowFocus: false,
    refetchOnReconnect: false,
  });

  const resolvedSlug = blogSlug !== undefined ? blogSlug : fetchedSlug;
  const isAdmin = Boolean(user.roles?.includes('ADMIN'));
  const workspaceHref = resolvedSlug ? PATHS.DASHBOARD : PATHS.COFFEE_CHATS;

  useEffect(() => {
    if (!isOpen) return;

    const handleClickOutside = (event: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(event.target as Node)) {
        setIsOpen(false);
      }
    };
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setIsOpen(false);
      }
    };

    document.addEventListener('mousedown', handleClickOutside);
    document.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, [isOpen]);

  const handleLogout = useCallback(async () => {
    setIsOpen(false);
    await queryClient.cancelQueries({ queryKey: ACTIVE_BLOG_QUERY_PREFIX });
    queryClient.setQueryData(memberKeys.profile(), null);
    await logoutAction();
    queryClient.removeQueries({ queryKey: ACTIVE_BLOG_QUERY_PREFIX });
    showToast('로그아웃되었습니다.');
    if (isProtectedPathname(pathname)) {
      router.replace(PATHS.HOME);
      window.scrollTo({ top: 0, behavior: 'auto' });
    } else {
      if (pathname === PATHS.HOME) {
        const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
        window.scrollTo({ top: 0, behavior: reduceMotion ? 'auto' : 'smooth' });
      }
      router.refresh();
    }
  }, [pathname, queryClient, router]);

  return (
    <div ref={containerRef} className="relative">
      <button
        type="button"
        onClick={() => {
          const nextOpen = !isOpen;
          setIsOpen(nextOpen);
          if (nextOpen && blogSlug === undefined && isBlogError) {
            void refetchActiveBlog();
          }
        }}
        aria-expanded={isOpen}
        aria-haspopup="menu"
        aria-label="프로필 메뉴 열기"
        className={`relative flex h-9 w-9 items-center justify-center overflow-hidden rounded-full border transition-all focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500 focus-visible:ring-offset-2 ${
          isOpen
            ? 'border-indigo-400 ring-2 ring-indigo-500/20'
            : 'border-gray-200 hover:opacity-90'
        }`}
      >
        <UserAvatar user={user} size={36} />
      </button>

      {isOpen && (
        <div
          role="menu"
          aria-label="내 계정 메뉴"
          className="absolute right-0 top-full z-50 mt-2 w-64 overflow-hidden rounded-2xl border border-gray-200/90 bg-white shadow-xl duration-150 animate-in fade-in-0 slide-in-from-top-1"
        >
          <div className="border-b border-gray-100 px-4 py-3.5">
            <div className="flex items-center gap-3">
              <div className="relative h-10 w-10 shrink-0 overflow-hidden rounded-full border border-gray-200">
                <UserAvatar user={user} size={40} />
              </div>
              <div className="min-w-0 flex-1 text-left">
                <p className="truncate text-sm font-bold text-gray-900">
                  {user.displayName || '사용자'}
                </p>
                <p className="truncate text-xs text-gray-500">{user.email || ''}</p>
              </div>
            </div>
          </div>

          <div className="space-y-0.5 p-1.5">
            {resolvedSlug ? (
              <Link
                href={`/@${resolvedSlug}`}
                role="menuitem"
                onClick={() => setIsOpen(false)}
                className="group flex items-center justify-between gap-2 rounded-xl px-3 py-2 text-[13px] font-medium text-gray-700 transition-colors hover:bg-gray-50 hover:text-indigo-600"
              >
                <span className="flex items-center gap-2.5">
                  <BookOpen className="h-4 w-4 text-gray-400 transition-colors group-hover:text-indigo-600" />
                  <span>내 블로그</span>
                </span>
                <span className="max-w-[100px] truncate text-[11px] font-normal text-gray-400 group-hover:text-indigo-500">
                  @{resolvedSlug}
                </span>
              </Link>
            ) : resolvedSlug === null ? (
              <Link
                href="/dashboard/welcome"
                role="menuitem"
                onClick={() => setIsOpen(false)}
                className="group flex items-center gap-2.5 rounded-xl px-3 py-2 text-[13px] font-medium text-indigo-600 transition-colors hover:bg-indigo-50/70"
              >
                <Sparkles className="h-4 w-4 text-indigo-500" />
                <span>블로그 개설하기</span>
              </Link>
            ) : blogSlug === undefined && isBlogPending ? (
              <div
                aria-hidden="true"
                className="h-9 animate-pulse rounded-xl bg-gray-100/80 px-3"
              />
            ) : null}

            <Link
              href={workspaceHref}
              role="menuitem"
              onClick={() => setIsOpen(false)}
              className="group flex items-center gap-2.5 rounded-xl px-3 py-2 text-[13px] font-medium text-gray-700 transition-colors hover:bg-gray-50 hover:text-indigo-600"
            >
              <LayoutDashboard className="h-4 w-4 text-gray-400 transition-colors group-hover:text-indigo-600" />
              <span>{resolvedSlug ? '내 공간 · 대시보드' : '내 공간'}</span>
            </Link>

            {resolvedSlug && (
              <Link
                href="/dashboard/posts"
                role="menuitem"
                onClick={() => setIsOpen(false)}
                className="group flex items-center gap-2.5 rounded-xl px-3 py-2 text-[13px] font-medium text-gray-700 transition-colors hover:bg-gray-50 hover:text-indigo-600"
              >
                <FileText className="h-4 w-4 text-gray-400 transition-colors group-hover:text-indigo-600" />
                <span>글 관리</span>
              </Link>
            )}

            <Link
              href={PATHS.COFFEE_CHATS}
              role="menuitem"
              onClick={() => setIsOpen(false)}
              className="group flex items-center gap-2.5 rounded-xl px-3 py-2 text-[13px] font-medium text-gray-700 transition-colors hover:bg-gray-50 hover:text-indigo-600"
            >
              <Coffee className="h-4 w-4 text-gray-400 transition-colors group-hover:text-indigo-600" />
              <span>커피챗 대화함</span>
            </Link>

            <Link
              href="/dashboard/settings"
              role="menuitem"
              onClick={() => setIsOpen(false)}
              className="group flex items-center gap-2.5 rounded-xl px-3 py-2 text-[13px] font-medium text-gray-700 transition-colors hover:bg-gray-50 hover:text-indigo-600"
            >
              <Settings className="h-4 w-4 text-gray-400 transition-colors group-hover:text-indigo-600" />
              <span>설정</span>
            </Link>

            {isAdmin && (
              <>
                <div className="my-1 border-t border-gray-100" />
                <Link
                  href="/admin"
                  role="menuitem"
                  onClick={() => setIsOpen(false)}
                  className="group flex items-center justify-between gap-2 rounded-xl px-3 py-2 text-[13px] font-semibold text-slate-800 transition-colors hover:bg-slate-100/80 hover:text-indigo-600"
                >
                  <span className="flex items-center gap-2.5">
                    <ShieldCheck className="h-4 w-4 text-indigo-600" />
                    <span>플랫폼 관리</span>
                  </span>
                  <span className="rounded-md bg-slate-900 px-1.5 py-0.5 text-[10px] font-bold tracking-wide text-white">
                    ADMIN
                  </span>
                </Link>
              </>
            )}
          </div>

          <div className="border-t border-gray-100 bg-gray-50/70 p-1.5">
            <button
              type="button"
              role="menuitem"
              onClick={handleLogout}
              className="group flex w-full items-center gap-2.5 rounded-xl px-3 py-2 text-left text-xs font-semibold text-gray-600 transition-colors hover:bg-white hover:text-red-600"
            >
              <LogOut className="h-4 w-4 text-gray-400 transition-colors group-hover:text-red-500" />
              <span>로그아웃</span>
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
