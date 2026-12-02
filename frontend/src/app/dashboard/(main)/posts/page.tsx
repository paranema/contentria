import { getActiveBlog } from '@/features/publishing/api/blogs';
import { getMyPosts } from '@/features/publishing/api/posts';
import { postColumns } from '@/features/publishing/components/dashboard/postColumns';
import CustomPagination from '@/shared/components/CustomPagination';
import { DataTable } from '@/shared/components/DataTable';
import { FileText, SquarePen } from 'lucide-react';
import { Metadata } from 'next';
import Link from 'next/link';
import { notFound, redirect } from 'next/navigation';

export const metadata: Metadata = {
  title: '글 관리 | 대시보드',
};

interface PostPageProps {
  searchParams: Promise<{
    page?: string;
  }>;
}

export default async function PostsPage({ searchParams }: PostPageProps) {
  const { page } = await searchParams;

  // URL 쿼리의 페이지 번호(1부터 시작)를 API 페이지 인덱스(0부터 시작)로 변환합니다.
  const currentPage = page ? Math.max(0, parseInt(page, 10) - 1) : 0;
  if (page && (isNaN(currentPage) || parseInt(page, 10) < 1)) {
    notFound();
  }

  const { activeBlog } = await getActiveBlog();
  if (!activeBlog) {
    redirect('/dashboard/welcome');
  }

  const postsPage = await getMyPosts(activeBlog.slug, currentPage);
  if (currentPage >= postsPage.totalPages && postsPage.totalPages > 0) {
    notFound();
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-2 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <div className="flex items-center gap-2">
            <h1 className="text-2xl font-bold tracking-tight text-gray-900">글 관리</h1>
            <span className="rounded-md bg-gray-100 px-2 py-0.5 font-mono text-xs font-medium text-gray-600">
              @{activeBlog.slug}
            </span>
          </div>
          <p className="mt-1 text-sm text-gray-500">
            작성 중인 임시저장 글과 공개·비공개 상태의 글을 관리합니다.
          </p>
        </div>

        <span className="text-xs font-medium text-gray-500">
          총{' '}
          <strong className="font-bold tabular-nums text-gray-900">{postsPage.totalItems}</strong>개
        </span>
      </div>

      <DataTable
        columns={postColumns}
        data={postsPage.items}
        emptyState={
          <div className="flex flex-col items-center justify-center rounded-2xl border border-dashed border-gray-200 bg-white px-6 py-16 text-center">
            <div className="mb-3 flex h-11 w-11 items-center justify-center rounded-full bg-indigo-50 text-indigo-600">
              <FileText className="h-5 w-5" />
            </div>
            <h2 className="text-base font-semibold text-gray-900">아직 작성한 글이 없습니다</h2>
            <p className="mt-1 max-w-sm break-keep text-xs text-gray-500">
              첫 번째 글을 작성해 임시 저장하거나 블로그에 바로 발행해 보세요.
            </p>
            <Link
              href="/dashboard/posts/new"
              className="mt-5 inline-flex items-center gap-1.5 rounded-xl bg-indigo-600 px-4 py-2 text-xs font-semibold text-white transition hover:bg-indigo-700"
            >
              <SquarePen className="h-3.5 w-3.5" />새 글 쓰기
            </Link>
          </div>
        }
      />

      {postsPage.totalPages > 1 && (
        <div className="pt-2">
          <CustomPagination totalPages={postsPage.totalPages} />
        </div>
      )}
    </div>
  );
}
