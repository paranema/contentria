import { ArrowUpRight, TrendingUp } from 'lucide-react';
import Link from 'next/link';
import { PopularPost } from '../types';

interface PopularPostListProps {
  posts: PopularPost[];
  /** 공개 게시글 주소(/@{blogSlug}/{postSlug})를 구성하기 위한 블로그 슬러그입니다. */
  blogSlug: string;
}

/** 인기 게시글 순위와 조회수를 표시하며, 클릭 시 발행된 글을 새 탭으로 엽니다. */
export default function PopularPostList({ posts, blogSlug }: PopularPostListProps) {
  if (!posts || posts.length === 0) {
    return (
      <div className="flex flex-col items-center justify-center rounded-xl border border-dashed border-gray-200 bg-gray-50/70 px-4 py-12 text-center">
        <div className="mb-2.5 flex h-9 w-9 items-center justify-center rounded-full bg-indigo-50 text-indigo-600">
          <TrendingUp className="h-4 w-4" />
        </div>
        <p className="text-sm font-medium text-gray-700">아직 집계된 인기 게시글이 없습니다</p>
        <p className="mt-0.5 text-xs text-gray-500">
          발행된 글에 독자 방문이 쌓이면 최근 30일 상위 5개 글이 표시됩니다.
        </p>
      </div>
    );
  }

  return (
    <ol className="divide-y divide-gray-100">
      {posts.map((post, index) => (
        <li key={post.postId}>
          <Link
            href={`/@${blogSlug}/${post.slug}`}
            target="_blank"
            className="group flex items-center justify-between gap-4 rounded-lg px-2 py-3 transition-colors hover:bg-gray-50"
          >
            <div className="flex min-w-0 items-center gap-3">
              <span
                className={`flex h-6 w-6 shrink-0 items-center justify-center rounded-md text-xs font-bold tabular-nums ${
                  index === 0 ? 'bg-indigo-600 text-white' : 'bg-gray-100 text-gray-600'
                }`}
              >
                {index + 1}
              </span>
              <span className="truncate text-sm font-medium text-gray-800 group-hover:text-indigo-600">
                {post.title}
              </span>
              <ArrowUpRight className="h-3.5 w-3.5 shrink-0 text-gray-300 opacity-0 transition-opacity group-hover:opacity-100" />
            </div>

            <span className="shrink-0 rounded-md bg-gray-100 px-2 py-0.5 text-xs font-medium tabular-nums text-gray-600">
              조회 {post.views.toLocaleString()}
            </span>
          </Link>
        </li>
      ))}
    </ol>
  );
}
