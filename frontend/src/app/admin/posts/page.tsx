import { Metadata } from 'next';
import { notFound } from 'next/navigation';
import { getAdminBlogs, getAdminPosts } from '../_api/admin';
import AdminPostsClient, { ContentAdminTab } from './_components/AdminPostsClient';

export const metadata: Metadata = {
  title: '콘텐츠 관리',
};

interface AdminPostsPageProps {
  searchParams: Promise<{
    tab?: string;
    q?: string;
    status?: string;
    page?: string;
  }>;
}

const ALLOWED_POST_STATUSES = new Set(['PUBLISHED', 'PRIVATE']);

export default async function AdminPostsPage({ searchParams }: AdminPostsPageProps) {
  const params = await searchParams;
  const tab: ContentAdminTab = params.tab === 'blogs' ? 'blogs' : 'posts';
  const q = params.q?.trim() ?? '';
  const normalizedStatus = params.status?.trim().toUpperCase() ?? '';
  const status =
    tab === 'posts' && ALLOWED_POST_STATUSES.has(normalizedStatus) ? normalizedStatus : '';

  const currentPage = params.page ? Math.max(0, parseInt(params.page, 10) - 1) : 0;
  if (params.page && (Number.isNaN(currentPage) || parseInt(params.page, 10) < 1)) {
    notFound();
  }

  if (tab === 'blogs') {
    const blogPage = await getAdminBlogs({
      q: q || undefined,
      page: currentPage,
      size: 20,
    });
    if (currentPage >= blogPage.totalPages && blogPage.totalPages > 0) {
      notFound();
    }
    return (
      <AdminPostsClient
        tab="blogs"
        postPage={null}
        blogPage={blogPage}
        filters={{ q, status: '' }}
      />
    );
  }

  const postPage = await getAdminPosts({
    q: q || undefined,
    status: status || undefined,
    page: currentPage,
    size: 20,
  });
  if (currentPage >= postPage.totalPages && postPage.totalPages > 0) {
    notFound();
  }

  return (
    <AdminPostsClient tab="posts" postPage={postPage} blogPage={null} filters={{ q, status }} />
  );
}
