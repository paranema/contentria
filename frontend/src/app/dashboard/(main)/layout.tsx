import DashboardHeader from '@/app/dashboard/_components/DashboardHeader';
import DashboardSidebar from '@/app/dashboard/_components/DashboardSidebar';
import Footer from '@/app/_components/Footer';
import { getActiveBlog } from '@/features/publishing/api/blogs';

export default async function DashboardLayout({ children }: { children: React.ReactNode }) {
  const { blogs, activeBlog } = await getActiveBlog();

  // 블로그가 없는 회원도 커피챗·알림·구독 목록·계정 설정을 이용할 수 있으므로 레이아웃에서는 리다이렉트하지 않습니다.
  // 블로그가 필수인 하위 페이지(통계 홈, 글 관리, 카테고리 관리)에서 개별적으로 /dashboard/welcome으로 이동시킵니다.
  return (
    <div className="grid min-h-[100dvh] grid-rows-[auto_1fr_auto] bg-gray-50/60 antialiased">
      <DashboardHeader
        blogs={blogs}
        blog={activeBlog}
        showMobileNav
        showWriteButton={Boolean(activeBlog)}
      />

      <div className="mx-auto grid w-full max-w-7xl grid-cols-1 gap-8 px-4 py-8 sm:px-6 md:grid-cols-[248px_minmax(0,1fr)] lg:gap-10">
        <DashboardSidebar blogs={blogs} blog={activeBlog} />
        <main className="min-w-0">{children}</main>
      </div>

      <Footer />
    </div>
  );
}
