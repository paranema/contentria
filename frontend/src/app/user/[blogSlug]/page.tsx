import Link from 'next/link';
import { BookOpenText, PenLine } from 'lucide-react';
import { getCounts } from '@/features/interaction/api/interactions';
import { InteractionCounts } from '@/features/interaction/types';
import { getPostMediaPreviews } from '@/features/media/api/videos';
import { PostMediaPreview } from '@/features/media/types';
import { getPublishedPosts } from '@/features/publishing/api/posts';
import PostCard from '@/features/publishing/components/blog/PostCard';
import CustomPagination from '@/shared/components/CustomPagination';
import { Button } from '@/shared/ui/button';
import { getBlogLayoutData } from '../../_composition/blog';
import { viewerOf } from '../../_composition/viewer';
import { Metadata } from 'next';
import { notFound } from 'next/navigation';
import VisitTracker from '@/features/analytics/components/VisitTracker';

interface UserBlogPageProps {
  params: Promise<{
    blogSlug: string;
  }>;
  searchParams: Promise<{
    page?: string;
    category?: string;
  }>;
}

export async function generateMetadata({ params }: UserBlogPageProps): Promise<Metadata> {
  const { blogSlug: rawSlug } = await params;
  const blogSlug = decodeURIComponent(rawSlug);

  const layout = await getBlogLayoutData(blogSlug);
  if (!layout) {
    return {
      title: '블로그를 찾을 수 없습니다.',
      description: '요청하신 페이지를 찾을 수 없습니다.',
    };
  }

  return {
    title: `${layout.blog.title} (@${layout.blog.slug}) | Contentria`,
    description:
      layout.blog.description ??
      `${layout.owner?.displayName ?? layout.blog.title}님의 블로그입니다.`,
  };
}

export default async function BlogPage({ params, searchParams }: UserBlogPageProps) {
  const { blogSlug: rawSlug } = await params;
  const blogSlug = decodeURIComponent(rawSlug);
  const { page, category } = await searchParams;

  const currentPage = page ? Math.max(0, parseInt(page, 10) - 1) : 0;
  if (page && (isNaN(currentPage) || parseInt(page, 10) < 1)) {
    notFound();
  }

  const layout = await getBlogLayoutData(blogSlug);
  if (!layout) {
    notFound();
  }
  // 해당 블로그에 존재하지 않는 카테고리로 접근하면 404 페이지를 반환합니다.
  if (category && !layout.categories.some((c) => c.slug === category)) {
    notFound();
  }

  const postsPage = await getPublishedPosts(blogSlug, currentPage, category);
  if (currentPage >= postsPage.totalPages && postsPage.totalPages > 0) {
    notFound();
  }

  const posts = postsPage.items;
  const postIds = posts.map((post) => post.postId);
  const emptyCounts: InteractionCounts = { likes: {}, comments: {}, subscribers: {} };
  const emptyPreviews: Record<string, PostMediaPreview> = {};

  // 현재 페이지 게시글들의 좋아요·댓글 수와 영상·이미지 미리보기, 소유자 여부를 병렬로 조회합니다.
  const [counts, mediaPreviews, { viewer }] = await Promise.all([
    postIds.length > 0 ? getCounts({ postIds }).catch(() => emptyCounts) : emptyCounts,
    postIds.length > 0 ? getPostMediaPreviews(postIds).catch(() => emptyPreviews) : emptyPreviews,
    viewerOf(layout.blog.ownerId),
  ]);

  const totalPages = postsPage.totalPages;
  const categoryById = new Map(layout.categories.map((c) => [c.id, c.name]));
  const activeCategoryName = layout.categories.find((c) => c.slug === category)?.name;

  return (
    <>
      <VisitTracker blogId={layout.blog.blogId} />

      <div className="w-full max-w-4xl">
        <div className="mb-6 flex flex-wrap items-end justify-between gap-3 border-b border-gray-200/80 pb-4">
          <div>
            {category && (
              <div className="mb-1 flex items-center gap-1.5 text-xs text-gray-500">
                <Link
                  href={`/@${blogSlug}`}
                  className="font-medium transition-colors hover:text-indigo-600"
                >
                  전체 글
                </Link>
                <span className="text-gray-300">/</span>
                <span className="font-semibold text-indigo-600">{activeCategoryName}</span>
              </div>
            )}
            <h1 className="text-xl font-bold tracking-tight text-gray-900 sm:text-2xl">
              {category ? activeCategoryName : '전체 글'}
            </h1>
          </div>

          <span className="text-xs font-medium text-gray-500">
            총 <span className="font-semibold text-gray-800">{postsPage.totalItems}</span>개의 글
          </span>
        </div>

        {posts.length > 0 ? (
          <div className="flex flex-col divide-y divide-gray-100">
            {posts.map((post) => {
              const preview = mediaPreviews[post.postId];
              return (
                <PostCard
                  key={post.postId}
                  blogSlug={blogSlug}
                  post={post}
                  categoryName={
                    !category && post.categoryId ? categoryById.get(post.categoryId) : undefined
                  }
                  counts={{
                    likes: counts.likes[post.postId] ?? 0,
                    comments: counts.comments[post.postId] ?? 0,
                  }}
                  media={
                    preview
                      ? {
                          thumbnailUrl: preview.thumbnailUrl,
                          hasVideo: Boolean(preview.videoState),
                          isVideoReady: preview.videoState === 'COMPLETED',
                          videoDurationMs: preview.videoDurationMs,
                        }
                      : undefined
                  }
                />
              );
            })}
          </div>
        ) : (
          <div className="flex flex-col items-center justify-center rounded-2xl border border-dashed border-gray-200 bg-gray-50/50 px-6 py-16 text-center">
            <div className="mb-3 flex h-11 w-11 items-center justify-center rounded-full bg-indigo-50 text-indigo-600">
              <BookOpenText className="h-5 w-5" />
            </div>
            <p className="text-sm font-semibold text-gray-900">
              {category
                ? `'${activeCategoryName}' 카테고리에 발행된 글이 없습니다`
                : '아직 발행된 글이 없습니다'}
            </p>
            <p className="mt-1 text-xs text-gray-500">
              {viewer === 'owner'
                ? '새로운 글을 작성하고 독자들과 이야기를 나누어 보세요.'
                : '새로운 글이 발행되면 이곳에 표시됩니다.'}
            </p>
            {viewer === 'owner' && (
              <Button
                asChild
                size="sm"
                className="mt-5 bg-indigo-600 text-white hover:bg-indigo-700"
              >
                <Link href="/dashboard/posts/new">
                  <PenLine className="h-4 w-4" />새 글 작성하기
                </Link>
              </Button>
            )}
          </div>
        )}

        {totalPages > 1 && (
          <div className="mt-10">
            <CustomPagination totalPages={totalPages} />
          </div>
        )}
      </div>
    </>
  );
}
