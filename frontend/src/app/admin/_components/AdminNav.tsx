'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import {
  ArrowUpRight,
  BarChart3,
  FileText,
  LayoutDashboard,
  RefreshCw,
  ShieldCheck,
  Users,
} from 'lucide-react';
import { MyProfile } from '@/features/member/types';
import UserAvatar from '@/app/_components/UserAvatar';

interface AdminNavProps {
  onNavigate?: () => void;
}

const adminNavItems = [
  {
    path: '/admin',
    label: '플랫폼 현황',
    icon: BarChart3,
    exact: true,
  },
  {
    path: '/admin/members',
    label: '회원 관리',
    icon: Users,
    exact: false,
  },
  {
    path: '/admin/posts',
    label: '콘텐츠 관리',
    icon: FileText,
    exact: false,
  },
  {
    path: '/admin/curation',
    label: '큐레이션 수집',
    icon: RefreshCw,
    exact: false,
  },
] as const;

/** 데스크톱 사이드바 상단과 모바일 드로어 상단에 표시되는 운영자 상태 요약 카드입니다. */
export function AdminOperatorCard({
  user,
  blogSlug,
}: {
  user: MyProfile;
  blogSlug: string | null;
}) {
  return (
    <div className="space-y-3.5">
      <div className="inline-flex items-center gap-1.5 rounded-lg bg-slate-900 px-2.5 py-1 text-[11px] font-bold tracking-wide text-white">
        <ShieldCheck className="h-3.5 w-3.5 text-indigo-300" />
        <span>플랫폼 운영 콘솔</span>
      </div>

      <div className="flex items-center gap-3">
        <div className="relative h-10 w-10 shrink-0 overflow-hidden rounded-full border border-gray-200">
          <UserAvatar user={user} size={40} />
        </div>
        <div className="min-w-0 flex-1">
          <p className="truncate text-sm font-bold text-gray-900">{user.displayName || '관리자'}</p>
          <p className="truncate text-xs text-gray-500">{user.email}</p>
        </div>
      </div>

      <div className="border-t border-gray-100 pt-3">
        <Link
          href="/dashboard"
          className="group flex items-center justify-between rounded-xl bg-gray-50 px-3 py-2 text-xs font-semibold text-gray-700 transition-colors hover:bg-indigo-50 hover:text-indigo-700"
        >
          <span className="flex items-center gap-2">
            <LayoutDashboard className="h-3.5 w-3.5 text-gray-400 transition-colors group-hover:text-indigo-600" />
            <span>내 블로그 스튜디오</span>
          </span>
          <span className="flex items-center gap-1 text-[11px] font-normal text-gray-400 group-hover:text-indigo-600">
            {blogSlug ? `@${blogSlug}` : '이동'}
            <ArrowUpRight className="h-3 w-3" />
          </span>
        </Link>
      </div>
    </div>
  );
}

/** 데스크톱 사이드바와 모바일 드로어가 공유하는 플랫폼 관리 내비게이션입니다. */
export default function AdminNav({ onNavigate }: AdminNavProps) {
  const pathname = usePathname();

  return (
    <nav className="px-3 py-1" aria-label="플랫폼 관리 메뉴">
      <p className="mb-2 px-3 text-[11px] font-semibold tracking-wide text-gray-400">운영 메뉴</p>
      <ul className="space-y-0.5">
        {adminNavItems.map((item) => {
          const Icon = item.icon;
          const isActive = item.exact
            ? pathname === item.path
            : pathname === item.path || pathname.startsWith(`${item.path}/`);

          return (
            <li key={item.path}>
              <Link
                href={item.path}
                onClick={onNavigate}
                aria-current={isActive ? 'page' : undefined}
                className={`flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm transition-colors ${
                  isActive
                    ? 'shadow-xs bg-slate-900 font-semibold text-white'
                    : 'font-medium text-gray-600 hover:bg-gray-100/80 hover:text-gray-900'
                }`}
              >
                <Icon
                  className={`h-[18px] w-[18px] shrink-0 ${
                    isActive ? 'text-indigo-300' : 'text-gray-400'
                  }`}
                />
                <span>{item.label}</span>
              </Link>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}
