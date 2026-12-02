import GuestHomeSidebar from '@/app/(home)/_components/GuestHomeSidebar';
import GuestPlatformBanner from '@/app/(home)/_components/GuestPlatformBanner';
import MemberHomeSidebar from '@/app/(home)/_components/MemberHomeSidebar';
import { getHomeFeedPosts } from '@/app/_composition/posts';
import { getCounts, getMySubscriptions } from '@/features/interaction/api/interactions';
import { getMyProfileOrNull } from '@/features/member/api/profile';
import { getMyBlogs } from '@/features/publishing/api/blogs';
import RecentPostsSection, {
  HomeFeedFilter,
} from '@/features/publishing/components/home/RecentPostsSection';

/** 홈 화면 탐색 피드에 노출할 최신 게시글 최대 개수입니다. */
const HOME_FEED_LIMIT = 12;

/**
 * 비로그인 방문자와 로그인 회원 모두 동일한 2단 탐색 레이아웃을 사용하는 플랫폼 홈 화면입니다.
 * 좌측 주 영역에는 실제 발행된 글·동영상 피드를 배치하고, 우측 사이드바만 로그인 여부에 맞춰 전환합니다.
 */
export default async function HomePage({
  searchParams,
}: {
  searchParams: Promise<{ filter?: string }>;
}) {
  const { filter: rawFilter } = await searchParams;
  const filter: HomeFeedFilter = rawFilter === 'video' ? 'video' : 'all';

  const [user, feed] = await Promise.all([
    getMyProfileOrNull(),
    getHomeFeedPosts({ limit: HOME_FEED_LIMIT, hasVideo: filter === 'video' }),
  ]);

  let sidebar: React.ReactNode = <GuestHomeSidebar />;

  if (user) {
    const [blogs, subscriptions] = await Promise.all([
      getMyBlogs().catch(() => []),
      getMySubscriptions().catch(() => []),
    ]);
    const subscribedBlogIds = subscriptions.slice(0, 5).map((sub) => sub.blogId);
    const subscriberCounts: Record<string, number> =
      subscribedBlogIds.length > 0
        ? (
            await getCounts({ blogIds: subscribedBlogIds }).catch(() => ({
              likes: {},
              comments: {},
              subscribers: {} as Record<string, number>,
            }))
          ).subscribers
        : {};

    sidebar = (
      <MemberHomeSidebar
        user={user}
        blogs={blogs}
        subscriptions={subscriptions}
        subscriberCounts={subscriberCounts}
      />
    );
  }

  return (
    <div className="bg-gray-50/40 py-8 md:py-10">
      <div className="mx-auto max-w-6xl px-6">
        {!user && <GuestPlatformBanner />}

        <div className="grid grid-cols-1 gap-8 lg:grid-cols-[1fr_300px] lg:gap-10">
          <RecentPostsSection posts={feed.posts} filter={filter} isSignedIn={Boolean(user)} />
          {sidebar}
        </div>
      </div>
    </div>
  );
}
