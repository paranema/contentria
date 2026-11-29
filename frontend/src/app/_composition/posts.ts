import { getCounts } from '@/features/interaction/api/interactions';
import { InteractionCounts } from '@/features/interaction/types';
import { getPostMediaPreviews } from '@/features/media/api/videos';
import { PostMediaPreview } from '@/features/media/types';
import { getPublicProfiles } from '@/features/member/api/profile';
import { PublicProfile } from '@/features/member/types';
import { getRecentPosts } from '@/features/publishing/api/posts';
import { RecentPostCard } from '@/features/publishing/components/home/RecentPostsSection';
import { PostListItem } from '@/features/publishing/types';

/** 글 목록 항목에 작성자 프로필을 결합한 데이터입니다. (04-context-map, 조회 조합: 글 목록) */
export interface PostWithAuthor extends PostListItem {
  author: PublicProfile | null;
}

/** 페이지 내 모든 글의 작성자 프로필을 한 번의 요청으로 일괄 조회해 결합합니다. */
export async function withAuthors(items: PostListItem[]): Promise<PostWithAuthor[]> {
  const profiles = await getPublicProfiles(items.map((item) => item.authorId));
  const byId = new Map(profiles.map((profile) => [profile.accountId, profile]));
  return items.map((item) => ({ ...item, author: byId.get(item.authorId) ?? null }));
}

/** 홈 화면 탐색 피드에 표시할 최신 발행 글과 작성자 프로필, 좋아요·댓글 수, 영상·이미지 미리보기를 일괄 조합합니다. */
export async function getHomeFeedPosts(options: { limit: number; hasVideo?: boolean }): Promise<{
  posts: RecentPostCard[];
  totalItems: number;
}> {
  const page = await getRecentPosts({ hasVideo: options.hasVideo });
  const items = page.items.slice(0, options.limit);
  if (items.length === 0) {
    return { posts: [], totalItems: page.totalItems };
  }

  const postIds = items.map((item) => item.postId);
  const emptyCounts: InteractionCounts = { likes: {}, comments: {}, subscribers: {} };
  const emptyPreviews: Record<string, PostMediaPreview> = {};

  const [postsWithAuthor, counts, mediaPreviews] = await Promise.all([
    withAuthors(items).catch(() => items.map((item) => ({ ...item, author: null }))),
    getCounts({ postIds }).catch(() => emptyCounts),
    getPostMediaPreviews(postIds).catch(() => emptyPreviews),
  ]);

  const posts: RecentPostCard[] = postsWithAuthor.map((post) => {
    const preview = mediaPreviews[post.postId];
    const hasVideo = Boolean(options.hasVideo || preview?.videoState);
    const isVideoReady = preview?.videoState === 'COMPLETED';
    return {
      postId: post.postId,
      title: post.title,
      summary: post.summary,
      blogSlug: post.blogSlug,
      slug: post.slug,
      publishedAt: post.publishedAt,
      authorName: post.author?.displayName ?? null,
      authorPictureUrl: post.author?.pictureUrl ?? null,
      likeCount: counts.likes[post.postId] ?? 0,
      commentCount: counts.comments[post.postId] ?? 0,
      thumbnailUrl: preview?.thumbnailUrl ?? null,
      hasVideo,
      isVideoReady,
      videoDurationMs: preview?.videoDurationMs ?? null,
    };
  });

  return { posts, totalItems: page.totalItems };
}
