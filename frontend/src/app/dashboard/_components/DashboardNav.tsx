'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import {
  BarChart3,
  Bell,
  Bookmark,
  Coffee,
  FileText,
  FolderTree,
  Plus,
  Settings,
} from 'lucide-react';
import { useCoffeeChatUnreadCount } from '@/features/coffeechat/hooks/useCoffeeChatUnread';
import { BlogView, MAX_BLOGS_PER_MEMBER } from '@/features/publishing/types';
import { PATHS } from '@/shared/constants/paths';
import DashboardBlogSwitcher from './DashboardBlogSwitcher';
import SidebarMenuItem from './DashboardSidebarMenuItem';

interface DashboardNavProps {
  blogs: BlogView[];
  activeBlog: BlogView | null;
  /** 모바일 드로어에서 메뉴 클릭 시 시트를 닫기 위한 콜백입니다. */
  onNavigate?: () => void;
}

/**
 * 데스크톱 사이드바와 모바일 드로어가 공유하는 내 공간 내비게이션입니다.
 * 회원 공통 활동('내 활동')과 선택된 개별 블로그 관리('블로그 운영')를 두 그룹으로 분리합니다.
 */
export default function DashboardNav({ blogs, activeBlog, onNavigate }: DashboardNavProps) {
  const pathname = usePathname();
  const { data: coffeeChatUnread = 0 } = useCoffeeChatUnreadCount(true);

  const personalItems = [
    {
      path: PATHS.COFFEE_CHATS,
      label: '커피챗',
      icon: <Coffee size={18} />,
      badgeCount: coffeeChatUnread,
    },
    {
      path: '/dashboard/notifications',
      label: '알림',
      icon: <Bell size={18} />,
      badgeCount: 0,
    },
    {
      path: '/dashboard/subscriptions',
      label: '구독 중인 블로그',
      icon: <Bookmark size={18} />,
      badgeCount: 0,
    },
    {
      path: '/dashboard/settings',
      label: '설정',
      icon: <Settings size={18} />,
      badgeCount: 0,
    },
  ];

  const blogItems = [
    {
      path: '/dashboard',
      label: '통계 홈',
      icon: <BarChart3 size={18} />,
    },
    {
      path: '/dashboard/posts',
      label: '글 관리',
      icon: <FileText size={18} />,
    },
    {
      path: '/dashboard/categories',
      label: '카테고리 관리',
      icon: <FolderTree size={18} />,
    },
  ];

  return (
    <nav className="space-y-4 px-3 py-1">
      <div>
        <p className="mb-2 px-3 text-[11px] font-semibold tracking-wide text-gray-400">내 활동</p>
        <ul className="space-y-0.5">
          {personalItems.map((item) => (
            <li key={item.path}>
              <SidebarMenuItem
                path={item.path}
                label={item.label}
                icon={item.icon}
                isActive={pathname === item.path}
                disabled={false}
                badgeCount={item.badgeCount}
                onClick={onNavigate}
              />
            </li>
          ))}
        </ul>
      </div>

      <div className="border-t border-gray-100 pt-3.5">
        <div className="mb-2 flex items-center justify-between px-3">
          <p className="text-[11px] font-semibold tracking-wide text-gray-400">블로그 운영</p>
          <span className="font-mono text-[10px] text-gray-400">
            {blogs.length}/{MAX_BLOGS_PER_MEMBER}
          </span>
        </div>

        {activeBlog ? (
          <div className="space-y-1">
            <DashboardBlogSwitcher blogs={blogs} activeBlog={activeBlog} onNavigate={onNavigate} />

            <ul className="space-y-0.5">
              {blogItems.map((item) => (
                <li key={item.path}>
                  <SidebarMenuItem
                    path={item.path}
                    label={item.label}
                    icon={item.icon}
                    isActive={pathname === item.path}
                    disabled={false}
                    onClick={onNavigate}
                  />
                </li>
              ))}
            </ul>
          </div>
        ) : (
          <div className="px-2 py-1">
            <Link
              href="/dashboard/welcome"
              onClick={onNavigate}
              className={`flex items-center gap-2 rounded-xl border px-3 py-2.5 text-xs transition-colors ${
                pathname === '/dashboard/welcome'
                  ? 'border-indigo-200 bg-indigo-50/70 font-semibold text-indigo-700'
                  : 'border-dashed border-gray-200 font-medium text-gray-500 hover:border-indigo-300 hover:bg-indigo-50/40 hover:text-indigo-600'
              }`}
            >
              <Plus className="h-3.5 w-3.5 shrink-0" />
              <span>새 블로그 개설하기</span>
            </Link>
          </div>
        )}
      </div>
    </nav>
  );
}
