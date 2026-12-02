import DashboardNav from './DashboardNav';
import DashboardProfileCard from './DashboardProfileCard';
import { BlogView } from '@/features/publishing/types';

interface DashboardSidebarProps {
  blogs: BlogView[];
  blog: BlogView | null;
}

/**
 * 프로필 요약 카드와 관리 메뉴 카드를 세로로 고정 배치한 데스크톱 전용 사이드바입니다.
 * 모바일에서는 헤더의 DashboardMobileNav 드로어가 동일한 구성을 제공합니다.
 */
export default function DashboardSidebar({ blogs, blog }: DashboardSidebarProps) {
  return (
    <aside className="hidden md:block">
      <div className="sticky top-24 space-y-4">
        <div className="rounded-2xl border border-gray-200/80 bg-white p-5 shadow-sm">
          <DashboardProfileCard blog={blog} />
        </div>

        <div className="rounded-2xl border border-gray-200/80 bg-white py-3 shadow-sm">
          <DashboardNav blogs={blogs} activeBlog={blog} />
        </div>
      </div>
    </aside>
  );
}
