import { getDashboard } from '@/features/analytics/api/dashboard';
import Dashboard from '@/features/analytics/components/Dashboard';
import { analyticsKeys, DASHBOARD_RANGE } from '@/features/analytics/queryKeys';
import { getMyProfile } from '@/features/member/api/profile';
import { getActiveBlog } from '@/features/publishing/api/blogs';
import { getQueryClient } from '@/shared/lib/getQueryClient';
import { dehydrate, HydrationBoundary } from '@tanstack/react-query';
import { redirect } from 'next/navigation';

export default async function DashboardPage() {
  const [profile, { activeBlog }] = await Promise.all([getMyProfile(), getActiveBlog()]);

  // 개설된 블로그가 없는 상태로 접근한 경우 개설 화면으로 이동시킵니다.
  if (!activeBlog) {
    redirect('/dashboard/welcome');
  }

  const slug = activeBlog.slug;
  const queryClient = getQueryClient();
  await queryClient.prefetchQuery({
    queryKey: analyticsKeys.dashboard(slug, DASHBOARD_RANGE),
    queryFn: () => getDashboard(slug, DASHBOARD_RANGE),
  });

  return (
    <HydrationBoundary key={activeBlog.blogId} state={dehydrate(queryClient)}>
      <Dashboard blogSlug={slug} ownerName={profile.displayName} />
    </HydrationBoundary>
  );
}
