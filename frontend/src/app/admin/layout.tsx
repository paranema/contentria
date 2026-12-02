import { Metadata } from 'next';
import { redirect } from 'next/navigation';
import Footer from '@/app/_components/Footer';
import { getMyProfile } from '@/features/member/api/profile';
import { getActiveBlog } from '@/features/publishing/api/blogs';
import { PATHS } from '@/shared/constants/paths';
import AdminHeader from './_components/AdminHeader';
import AdminSidebar from './_components/AdminSidebar';

export const metadata: Metadata = {
  title: {
    default: '플랫폼 관리 콘솔 | Contentria',
    template: '%s | 플랫폼 관리 콘솔',
  },
};

export default async function AdminLayout({ children }: { children: React.ReactNode }) {
  const profile = await getMyProfile();

  // ADMIN 권한이 없는 일반 로그인 사용자는 즉시 블로거 대시보드로 돌려보냅니다.
  if (!profile.roles?.includes('ADMIN')) {
    redirect(PATHS.DASHBOARD);
  }

  const { activeBlog } = await getActiveBlog().catch(() => ({ blogs: [], activeBlog: null }));
  const primaryBlogSlug = activeBlog?.slug ?? null;

  return (
    <div className="grid min-h-[100dvh] grid-rows-[auto_1fr_auto] bg-slate-50/70 antialiased">
      <AdminHeader user={profile} blogSlug={primaryBlogSlug} />

      <div className="mx-auto grid w-full max-w-7xl grid-cols-1 gap-8 px-4 py-8 sm:px-6 md:grid-cols-[248px_minmax(0,1fr)] lg:gap-10">
        <AdminSidebar user={profile} blogSlug={primaryBlogSlug} />
        <main className="min-w-0">{children}</main>
      </div>

      <Footer />
    </div>
  );
}
