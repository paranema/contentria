import { ReactNode } from 'react';
import Image from 'next/image';
import Link from 'next/link';
import { ArrowRight } from 'lucide-react';
import { getHighResGoogleProfileImage } from '@/shared/lib/imageUtil';
import { BlogView } from '../../types';
import { BlogOwner } from './Sidebar';

interface PostAuthorCardProps {
  blog: BlogView;
  owner: BlogOwner | null;
  coffeeChatIntro?: string | null;
  actions?: ReactNode;
}

/**
 * 글 읽기 화면 본문 하단에 배치되는 작성자 및 블로그 소개 카드입니다.
 * 글을 끝까지 읽은 독자가 자연스럽게 블로그 탐색이나 구독으로 이어지도록 돕습니다.
 */
export default function PostAuthorCard({
  blog,
  owner,
  coffeeChatIntro,
  actions,
}: PostAuthorCardProps) {
  const profileImageUrl =
    getHighResGoogleProfileImage(owner?.pictureUrl ?? null, 160) ?? '/images/default-profile.png';
  const displayName = owner?.displayName ?? blog.title;
  const blogDescription = blog.description?.trim() || '꾸준히 기록하고 공유하는 공간입니다.';

  return (
    <section
      aria-label="작성자 및 블로그 정보"
      className="mt-10 rounded-2xl border border-gray-200/80 bg-gray-50/70 p-6 sm:p-7"
    >
      <div className="flex flex-col gap-5 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex min-w-0 items-start gap-4">
          <Link
            href={`/@${blog.slug}`}
            className="relative h-16 w-16 shrink-0 overflow-hidden rounded-full border border-gray-200 bg-white"
          >
            <Image
              src={profileImageUrl}
              alt={`${displayName} 프로필`}
              fill
              sizes="64px"
              className="object-cover"
            />
          </Link>

          <div className="min-w-0 flex-1">
            <div className="flex flex-wrap items-center gap-x-2 gap-y-0.5">
              <Link
                href={`/@${blog.slug}`}
                className="text-base font-bold text-gray-900 transition-colors hover:text-indigo-600 sm:text-lg"
              >
                {displayName}
              </Link>
              <Link
                href={`/@${blog.slug}`}
                className="text-xs font-medium text-gray-500 transition-colors hover:text-indigo-600"
              >
                @{blog.slug}
              </Link>
            </div>

            {blog.title && blog.title !== displayName && (
              <p className="mt-0.5 text-xs font-medium text-indigo-600">{blog.title}</p>
            )}

            <p className="mt-2 break-keep text-sm leading-relaxed text-gray-600">
              {blogDescription}
            </p>

            {coffeeChatIntro && (
              <p className="mt-2 rounded-lg border border-indigo-100 bg-white/80 px-3 py-2 text-xs leading-relaxed text-slate-600">
                <span className="mr-1.5 font-semibold text-indigo-600">커피챗 환영</span>
                <span>{coffeeChatIntro}</span>
              </p>
            )}

            <Link
              href={`/@${blog.slug}`}
              className="mt-3 inline-flex items-center gap-1 text-xs font-semibold text-gray-700 transition-colors hover:text-indigo-600"
            >
              블로그의 다른 글 보기
              <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </div>
        </div>

        {actions && <div className="shrink-0 sm:pl-4">{actions}</div>}
      </div>
    </section>
  );
}
