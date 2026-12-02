import { redirect } from 'next/navigation';
import { getActiveBlog } from '@/features/publishing/api/blogs';
import DashboardHeader from '@/app/dashboard/_components/DashboardHeader';

export default async function EditorLayout({ children }: { children: React.ReactNode }) {
  const { blogs, activeBlog } = await getActiveBlog();

  // 블로그가 없는 상태에서 URL로 직접 접근하는 경우 개설 화면으로 이동시킵니다.
  if (!activeBlog) {
    redirect('/dashboard/welcome');
  }

  return (
    <div className="flex min-h-[100dvh] flex-col bg-gray-50/70 antialiased">
      <DashboardHeader blogs={blogs} blog={activeBlog} />
      <main className="flex flex-1 flex-col">{children}</main>
    </div>
  );
}
