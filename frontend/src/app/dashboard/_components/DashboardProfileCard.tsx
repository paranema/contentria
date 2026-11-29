'use client';

import Link from 'next/link';
import { ArrowUpRight, Plus } from 'lucide-react';
import UserAvatar from '@/app/_components/UserAvatar';
import { useMyProfile } from '@/features/member/hooks/useMyProfile';
import { BlogView } from '@/features/publishing/types';

interface DashboardProfileCardProps {
  blog: BlogView | null;
}

/**
 * 사이드바 상단에 원형 프로필 아바타, 회원 이름, 운영 중인 블로그 바로가기를 간결하게 표시하는 카드입니다.
 */
export default function DashboardProfileCard({ blog }: DashboardProfileCardProps) {
  const { data: user } = useMyProfile();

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
          <div className="mb-2.5 min-w-0">
            <p className="truncate text-xs font-semibold text-gray-800">{blog.title}</p>
            <p className="truncate font-mono text-[11px] text-gray-400">@{blog.slug}</p>
          </div>
          <Link
            href={`/@${blog.slug}`}
            target="_blank"
            className="inline-flex w-full items-center justify-center gap-1 rounded-xl border border-gray-200 bg-gray-50/70 px-3 py-2 text-xs font-medium text-gray-700 transition-colors hover:bg-gray-100 hover:text-gray-900"
          >
            <span>내 블로그 보기</span>
            <ArrowUpRight className="h-3.5 w-3.5 text-gray-500" />
          </Link>
        </div>
      ) : (
        <div className="mt-4 border-t border-gray-100 pt-3.5">
          <Link
            href="/dashboard/welcome"
            className="inline-flex w-full items-center justify-center gap-1 rounded-xl bg-indigo-600 px-3 py-2 text-xs font-semibold text-white transition hover:bg-indigo-700"
          >
            <Plus className="h-3.5 w-3.5" />
            <span>첫 블로그 개설하기</span>
          </Link>
        </div>
      )}
    </div>
  );
}
