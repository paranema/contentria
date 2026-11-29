'use client';

import { usePathname } from 'next/navigation';
import { Bell, Bookmark, FileText, FolderTree, BarChart3, Settings } from 'lucide-react';
import SidebarMenuItem from './DashboardSidebarMenuItem';

interface DashboardNavProps {
  blogSlug: string | null;
  /** 모바일 드로어에서 메뉴 클릭 시 시트를 닫기 위한 콜백입니다. */
  onNavigate?: () => void;
}

const navItems = [
  {
    path: '/dashboard',
    label: '블로그관리 홈',
    icon: <BarChart3 size={18} />,
    requiresBlog: false,
  },
  {
    path: '/dashboard/posts',
    label: '글 관리',
    icon: <FileText size={18} />,
    requiresBlog: true,
  },
  {
    path: '/dashboard/categories',
    label: '카테고리 관리',
    icon: <FolderTree size={18} />,
    requiresBlog: true,
  },
  {
    path: '/dashboard/notifications',
    label: '알림',
    icon: <Bell size={18} />,
    requiresBlog: false,
  },
  {
    path: '/dashboard/subscriptions',
    label: '구독 중인 블로그',
    icon: <Bookmark size={18} />,
    requiresBlog: false,
  },
  {
    path: '/dashboard/settings',
    label: '설정',
    icon: <Settings size={18} />,
    requiresBlog: false,
  },
];

/**
 * 데스크톱 사이드바와 모바일 드로어가 공유하는 대시보드 내비게이션입니다.
 */
export default function DashboardNav({ blogSlug, onNavigate }: DashboardNavProps) {
  const pathname = usePathname();

  return (
    <nav className="px-3 py-1">
      <p className="mb-2 px-3 text-[11px] font-semibold tracking-wide text-gray-400">관리 메뉴</p>
      <ul className="space-y-0.5">
        {navItems.map((item) => (
          <li key={item.path}>
            <SidebarMenuItem
              path={item.path}
              label={item.label}
              icon={item.icon}
              isActive={pathname === item.path}
              disabled={item.requiresBlog && !blogSlug}
              onClick={onNavigate}
            />
          </li>
        ))}
      </ul>
    </nav>
  );
}
