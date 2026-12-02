'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { ArrowUpRight, Plus, Sparkles } from 'lucide-react';
import UserAvatar from '@/app/_components/UserAvatar';
import { useMyProfile } from '@/features/member/hooks/useMyProfile';
import { BlogView } from '@/features/publishing/types';

interface DashboardProfileCardProps {
  blog: BlogView | null;
}

/**
 * 사이드바 상단에 원형 프로필 아바타, 회원 이름, 선택된 블로그 공개 페이지 바로가기를 표시하는 카드입니다.
 */
export default function DashboardProfileCard({ blog }: DashboardProfileCardProps) {
  const pathname = usePathname();
  const { data: user } = useMyProfile();
  const isWelcomePage = pathname === '/dashboard/welcome';

  return (
    <div className="flex flex-col">
      <div className="flex items-center gap-3">
        <div className="relative h-11 w-11 shrink-0 overflow-hidden rounded-full border border-gray-200 bg-gray-100">
          <UserAvatar user={user} size={44} />
        </div>
        <div className="min-w-0 flex-1">
          <p className="truncate text-sm font-bold text-gray-900">{user?.displayName ?? '회원'}</p>
          <p className="truncate text-xs text-gray-500">{user?.email ?? ''}</p>
        </div>
      </div>

      {blog ? (
        <div className="mt-4 border-t border-gray-100 pt-3.5">
          <Link
            href={`/@${blog.slug}`}
            target="_blank"
            className="inline-flex w-full items-center justify-center gap-1.5 rounded-xl border border-gray-200 bg-gray-50/70 px-3 py-2 text-xs font-medium text-gray-700 transition-colors hover:bg-gray-100 hover:text-gray-900"
          >
            <span className="truncate">내 블로그 보기 (@{blog.slug})</span>
            <ArrowUpRight className="h-3.5 w-3.5 shrink-0 text-gray-500" />
          </Link>
        </div>
      ) : (
        <div className="mt-4 border-t border-gray-100 pt-3.5">
          {isWelcomePage ? (
            <div className="inline-flex w-full items-center justify-center gap-1.5 rounded-xl border border-indigo-100 bg-indigo-50/60 px-3 py-2 text-xs font-semibold text-indigo-700">
              <Sparkles className="h-3.5 w-3.5" />
              <span>새 블로그 개설 중</span>
            </div>
          ) : (
            <Link
              href="/dashboard/welcome"
              className="inline-flex w-full items-center justify-center gap-1 rounded-xl bg-indigo-600 px-3 py-2 text-xs font-semibold text-white transition hover:bg-indigo-700"
            >
              <Plus className="h-3.5 w-3.5" />
              <span>새 블로그 개설하기</span>
            </Link>
          )}
        </div>
      )}
    </div>
  );
}
