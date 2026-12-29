import GuestPlatformBanner from '@/app/(home)/_components/GuestPlatformBanner';
import { getHomeFeedPosts } from '@/app/_composition/posts';
import { getAssemblyBills } from '@/features/curation/api/assemblyBills';
import { getHackerNews } from '@/features/curation/api/news';
import { getPolicyNews } from '@/features/curation/api/policyNews';
import { getTechJobs } from '@/features/curation/api/techJobs';
import { getGithubTrends } from '@/features/curation/api/trends';
import HomeCurationSection from '@/features/curation/components/HomeCurationSection';
import HomeTechJobsSection from '@/features/curation/components/HomeTechJobsSection';
import { getMyProfileOrNull } from '@/features/member/api/profile';
import RecentPostsSection, {
  HomeFeedFilter,
} from '@/features/publishing/components/home/RecentPostsSection';

/** 홈 화면 탐색 피드에 노출할 최신 게시글 최대 개수입니다. */
const HOME_FEED_LIMIT = 12;

/**
 * 플랫폼 통합 홈 화면입니다.
 * 비로그인 방문자에게는 상단 소개 배너를 함께 표시하고,
 * 모든 사용자에게 전체 폭(max-w-7xl) 기반의 일간 큐레이션(GitHub 트렌드 · 개발 뉴스 · 정책 브리핑 · 국회 법안)과 4열 블로그 최신 글 피드를 제공합니다.
 */
export default async function HomePage({
  searchParams,
}: {
  searchParams: Promise<{ filter?: string }>;
}) {
  const { filter: rawFilter } = await searchParams;
  const filter: HomeFeedFilter = rawFilter === 'video' ? 'video' : 'all';

  const [user, feed, trends, news, policyNews, assemblyBills, techJobs] = await Promise.all([
    getMyProfileOrNull(),
    getHomeFeedPosts({ limit: HOME_FEED_LIMIT, hasVideo: filter === 'video' }),
    getGithubTrends({ limit: 10 }),
    getHackerNews({ limit: 10 }),
    getPolicyNews({ limit: 10 }),
    getAssemblyBills({ limit: 10 }),
    getTechJobs({ limit: 1000 }),
  ]);

  return (
    <div className="bg-gray-50/40 pb-12 pt-4 sm:pb-16 sm:pt-8 md:pb-20 md:pt-10">
      <div className="mx-auto max-w-7xl px-4 sm:px-6">
        {!user && <GuestPlatformBanner />}

        {/* 외부 오픈소스·뉴스·채용 요약 문구가 구글 검색 결과 스니펫으로 잘못 추출되지 않도록 data-nosnippet을 지정합니다. */}
        <div data-nosnippet="">
          <HomeCurationSection
            trends={trends}
            news={news}
            policyNews={policyNews}
            assemblyBills={assemblyBills}
          />

          <HomeTechJobsSection jobs={techJobs} />
        </div>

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
