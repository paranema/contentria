import GuestPlatformBanner from '@/app/(home)/_components/GuestPlatformBanner';
import MemberHomeSidebar from '@/app/(home)/_components/MemberHomeSidebar';
import { getHomeFeedPosts } from '@/app/_composition/posts';
import { getGithubTrends } from '@/features/curation/api/trends';
import GithubTrendsHomeSection from '@/features/curation/components/GithubTrendsHomeSection';
import { getCounts, getMySubscriptions } from '@/features/interaction/api/interactions';
import { getMyProfileOrNull } from '@/features/member/api/profile';
import { getMyBlogs } from '@/features/publishing/api/blogs';
import RecentPostsSection, {
  HomeFeedFilter,
} from '@/features/publishing/components/home/RecentPostsSection';

/** 홈 화면 탐색 피드에 노출할 최신 게시글 최대 개수입니다. */
const HOME_FEED_LIMIT = 12;

/**
 * 플랫폼 홈 화면입니다.
 * 비로그인 방문자에게는 상단 배너 아래 3열 전체 폭 탐색 피드를 제공하고,
 * 로그인 회원에게는 좌측 2열 탐색 피드와 우측 내 블로그·구독 사이드바를 제공합니다.
 */
export default async function HomePage({
  searchParams,
}: {
  searchParams: Promise<{ filter?: string }>;
}) {
  const { filter: rawFilter } = await searchParams;
  const filter: HomeFeedFilter = rawFilter === 'video' ? 'video' : 'all';

  const [user, feed, trends] = await Promise.all([
    getMyProfileOrNull(),
    getHomeFeedPosts({ limit: HOME_FEED_LIMIT, hasVideo: filter === 'video' }),
    getGithubTrends({ limit: 10 }),
  ]);

  let sidebar: React.ReactNode = null;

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

        <GithubTrendsHomeSection page={trends} />

        {sidebar ? (
          <div className="grid grid-cols-1 gap-8 lg:grid-cols-[1fr_300px] lg:gap-10">
            <RecentPostsSection posts={feed.posts} filter={filter} isSignedIn columns={2} />
            {sidebar}
          </div>
        ) : (
          <RecentPostsSection posts={feed.posts} filter={filter} isSignedIn={false} columns={3} />
        )}
      </div>
    </div>
  );
}
