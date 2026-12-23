import GuestPlatformBanner from '@/app/(home)/_components/GuestPlatformBanner';
import { getHomeFeedPosts } from '@/app/_composition/posts';
import { getGithubTrends } from '@/features/curation/api/trends';
import GithubTrendsHomeSection from '@/features/curation/components/GithubTrendsHomeSection';
import { getMyProfileOrNull } from '@/features/member/api/profile';
import RecentPostsSection, {
  HomeFeedFilter,
} from '@/features/publishing/components/home/RecentPostsSection';

/** 홈 화면 탐색 피드에 노출할 최신 게시글 최대 개수입니다. */
const HOME_FEED_LIMIT = 12;

/**
 * 플랫폼 통합 홈 화면입니다.
 * 비로그인 방문자에게는 상단 소개 배너를 함께 표시하고,
 * 모든 사용자에게 전체 폭(max-w-7xl) 기반의 GitHub 트렌드 Top 10과 4열 블로그 최신 글 피드를 제공합니다.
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

  return (
    <div className="bg-gray-50/40 py-8 md:py-10">
      <div className="mx-auto max-w-7xl px-4 sm:px-6">
        {!user && <GuestPlatformBanner />}

        <GithubTrendsHomeSection page={trends} />

        <RecentPostsSection
          posts={feed.posts}
          filter={filter}
          isSignedIn={Boolean(user)}
          columns={4}
        />
      </div>
    </div>
  );
}
