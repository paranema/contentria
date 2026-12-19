import Link from 'next/link';
import { SquarePen } from 'lucide-react';

/**
 * 상단 헤더(홈·블로그·대시보드)에서 공통으로 사용하는 글쓰기 버튼입니다.
 * 옆에 배치되는 원형 아이콘 버튼(h-9, rounded-full)과 높이와 형태를 맞춥니다.
 */
export default function HeaderWriteButton() {
  return (
    <Link
      href="/dashboard/posts/new"
      aria-label="글쓰기"
      className="inline-flex h-9 w-9 items-center justify-center gap-1.5 rounded-full border border-gray-300 bg-white text-sm font-semibold text-gray-800 shadow-[0_1px_2px_rgba(0,0,0,0.03)] transition-colors hover:border-indigo-300 hover:bg-indigo-50/70 hover:text-indigo-700 focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500 focus-visible:ring-offset-2 sm:w-auto sm:px-4"
    >
      <SquarePen className="h-4 w-4 shrink-0" />
      <span className="hidden sm:inline">글쓰기</span>
    </Link>
  );
}
