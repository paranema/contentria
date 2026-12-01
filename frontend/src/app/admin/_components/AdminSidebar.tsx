import { MyProfile } from '@/features/member/types';
import AdminNav, { AdminOperatorCard } from './AdminNav';

interface AdminSidebarProps {
  user: MyProfile;
  blogSlug: string | null;
}

/** 데스크톱 전용 관리자 콘솔 좌측 사이드바입니다. */
export default function AdminSidebar({ user, blogSlug }: AdminSidebarProps) {
  return (
    <aside className="hidden md:block">
      <div className="sticky top-24 space-y-4">
        <div className="rounded-2xl border border-gray-200/80 bg-white p-5 shadow-sm">
          <AdminOperatorCard user={user} blogSlug={blogSlug} />
        </div>

        <div className="rounded-2xl border border-gray-200/80 bg-white py-3 shadow-sm">
          <AdminNav />
        </div>
      </div>
    </aside>
  );
}
