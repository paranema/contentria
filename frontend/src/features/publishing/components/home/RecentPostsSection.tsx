import { PATHS } from '@/shared/constants/paths';
import { formatPostDate } from '@/shared/lib/dateFormatUtil';
import {
  BookOpenText,
  Compass,
  Film,
  Heart,
  MessageCircle,
  PenLine,
  Play,
  User,
} from 'lucide-react';
import Image from 'next/image';
import Link from 'next/link';
import { formatPostSummary } from '../../markdown/summary';

export type HomeFeedFilter = 'all' | 'video';

/** 홈 화면에 표시할 최신 발행 글과 작성자·반응·미디어 미리보기 정보입니다. */
export interface RecentPostCard {
  postId: string;
  title: string;
  summary: string;
  blogSlug: string;
  slug: string;
  publishedAt: string | null;
  authorName: string | null;
  authorPictureUrl: string | null;
  likeCount: number;
  commentCount: number;
  thumbnailUrl: string | null;
  hasVideo: boolean;
  isVideoReady: boolean;
  videoDurationMs: number | null;
}

interface RecentPostsSectionProps {
  posts: RecentPostCard[];
  filter?: HomeFeedFilter;
  isSignedIn?: boolean;
  columns?: 2 | 3 | 4;
}

function avatarSrc(url: string): string {
  return url.replace(/=s\d+(-c)?$/, '=s96-c');
}

function formatDuration(durationMs: number | null): string {
  if (!durationMs || durationMs <= 0) return '동영상';
  const totalSeconds = Math.max(1, Math.round(durationMs / 1000));
  const minutes = Math.floor(totalSeconds / 60);
  const seconds = totalSeconds % 60;
  return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`;
}

/**
 * 전체 블로그의 최신 발행 글을 모아 홈 화면에 표시하는 탐색 피드 섹션입니다.
 * 첨부 영상 포스터·재생 시간 배지와 본문 이미지 썸네일을 함께 노출해 실제 콘텐츠로 플랫폼 특성을 보여줍니다.
 */
export default function RecentPostsSection({
  posts,
  filter = 'all',
  isSignedIn = false,
  columns = 4,
}: RecentPostsSectionProps) {
  const isVideoFilter = filter === 'video';
  const isCompact = columns === 4;
  const gridClassName =
    columns === 4
      ? 'grid grid-cols-1 gap-3 sm:grid-cols-2 sm:gap-4 lg:grid-cols-3 xl:grid-cols-4'
      : columns === 3
        ? 'grid grid-cols-1 gap-3 sm:grid-cols-2 sm:gap-5 lg:grid-cols-3'
        : 'grid grid-cols-1 gap-3 sm:grid-cols-2 sm:gap-5';

  return (
    <section>
      <div className="mb-4 flex flex-col gap-3 border-b border-gray-200/80 pb-3.5 sm:mb-6 sm:flex-row sm:items-end sm:justify-between sm:gap-4 sm:pb-4">
        <div>
          <span className="inline-flex items-center gap-1.5 text-xs font-bold tracking-wide text-indigo-600">
            <Compass className="h-3.5 w-3.5" />
            <span>플랫폼 탐색 피드</span>
          </span>
          <h1 className="mt-1 text-xl font-bold tracking-tight text-gray-900 sm:text-2xl">
            {isVideoFilter ? '동영상이 담긴 최신 글' : '전체 블로그 최신 글'}
          </h1>
          <p className="mt-0.5 break-keep text-xs text-gray-500 sm:mt-1 sm:text-sm">
            {isVideoFilter
              ? '글과 고화질 영상을 함께 담아 발행된 포스트를 모아봅니다.'
              : '여러 블로거가 각자의 공간에서 새로 발행한 이야기를 모아봅니다.'}
          </p>
        </div>

        <nav
          aria-label="게시글 필터"
          className="flex shrink-0 items-center gap-1 rounded-xl bg-gray-100 p-1"
        >
          <Link
            href={PATHS.HOME}
            className={`rounded-lg px-3.5 py-1.5 text-xs font-semibold transition-colors ${
              !isVideoFilter
                ? 'bg-white text-gray-900 shadow-sm'
                : 'text-gray-600 hover:text-gray-900'
            }`}
          >
            전체 글
          </Link>
          <Link
            href="/?filter=video"
            className={`inline-flex items-center gap-1.5 rounded-lg px-3.5 py-1.5 text-xs font-semibold transition-colors ${
              isVideoFilter
                ? 'bg-white text-indigo-600 shadow-sm'
                : 'text-gray-600 hover:text-gray-900'
            }`}
          >
            <Film className="h-3.5 w-3.5" />
            동영상 있는 글
          </Link>
        </nav>
      </div>

      {posts.length === 0 ? (
        <div className="flex flex-col items-center justify-center rounded-2xl border border-dashed border-gray-200 bg-white px-6 py-16 text-center">
          <div className="mb-4 flex h-12 w-12 items-center justify-center rounded-full bg-indigo-50 text-indigo-600">
            {isVideoFilter ? <Film className="h-6 w-6" /> : <BookOpenText className="h-6 w-6" />}
          </div>
          <h2 className="text-base font-semibold text-gray-900">
            {isVideoFilter ? '아직 동영상이 첨부된 글이 없습니다' : '아직 발행된 글이 없습니다'}
          </h2>
          <p className="mt-1.5 max-w-sm break-keep text-sm text-gray-500">
            {isVideoFilter
              ? '글 상단에 동영상을 첨부해 발행하면 이곳에서 포스터와 함께 소개됩니다.'
              : '가장 먼저 블로그를 개설하고 첫 번째 이야기를 남겨 보세요. 발행된 글은 이곳에 바로 소개됩니다.'}
          </p>
          <div className="mt-6 flex items-center gap-2.5">
            {isVideoFilter && (
              <Link
                href={PATHS.HOME}
                className="inline-flex items-center rounded-xl border border-gray-200 bg-white px-4 py-2.5 text-sm font-medium text-gray-700 transition hover:bg-gray-50"
              >
                전체 글 보기
              </Link>
            )}
            <Link
              href={isSignedIn ? '/dashboard/posts/new' : PATHS.SIGNUP}
              className="inline-flex items-center gap-1.5 rounded-xl bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-indigo-700"
            >
              <PenLine className="h-4 w-4" />
              {isSignedIn ? '새 글 작성하기' : '블로그 시작하기'}
            </Link>
          </div>
        </div>
      ) : (
        <div className={gridClassName}>
          {posts.map((post, index) => {
            const displayAuthor = post.authorName ?? `@${post.blogSlug}`;
            const hasMediaBanner = Boolean(post.thumbnailUrl || post.hasVideo);
            const summaryText = formatPostSummary(post.summary);

            return (
              <Link
                key={post.postId}
                href={`/@${post.blogSlug}/${post.slug}`}
                className="group flex flex-row-reverse items-start gap-3.5 overflow-hidden rounded-2xl border border-gray-200/80 bg-white p-3.5 shadow-sm transition duration-200 hover:-translate-y-0.5 hover:border-indigo-200 hover:shadow-md sm:flex-col sm:items-stretch sm:gap-0 sm:p-0"
              >
                {hasMediaBanner && (
                  <div className="relative mt-0.5 h-20 w-24 shrink-0 overflow-hidden rounded-xl border border-gray-100 bg-slate-100 sm:mt-0 sm:aspect-video sm:h-auto sm:w-full sm:rounded-none sm:border-x-0 sm:border-b sm:border-t-0">
                    {post.thumbnailUrl ? (
                      <Image
                        src={post.thumbnailUrl}
                        alt={post.title}
                        fill
                        priority={index < (isCompact ? 4 : 3)}
                        sizes={
                          isCompact
                            ? '(max-width: 640px) 96px, (max-width: 1024px) 50vw, (max-width: 1280px) 33vw, 25vw'
                            : '(max-width: 640px) 96px, (max-width: 1024px) 50vw, 420px'
                        }
                        className="object-cover transition duration-300 group-hover:scale-[1.02]"
                      />
                    ) : (
                      <div className="flex h-full w-full items-center justify-center bg-gradient-to-br from-slate-800 to-slate-900 text-slate-400">
                        <Film className="h-6 w-6 sm:h-8 sm:w-8" />
                      </div>
                    )}

                    {post.hasVideo && (
                      <>
                        <div className="pointer-events-none absolute inset-0 bg-gradient-to-t from-black/45 via-transparent to-transparent" />
                        {post.isVideoReady && (
                          <div className="pointer-events-none absolute inset-0 flex items-center justify-center">
                            <span className="flex h-8 w-8 items-center justify-center rounded-full bg-black/50 text-white backdrop-blur-sm transition duration-200 group-hover:scale-110 group-hover:bg-indigo-600/90 sm:h-11 sm:w-11">
                              <Play className="ml-0.5 h-3.5 w-3.5 fill-current sm:h-5 sm:w-5" />
                            </span>
                          </div>
                        )}
                        <span className="absolute bottom-1.5 right-1.5 inline-flex items-center gap-0.5 rounded-md bg-black/75 px-1.5 py-0.5 font-mono text-[10px] font-medium text-white backdrop-blur-sm sm:bottom-2.5 sm:right-2.5 sm:gap-1 sm:px-2 sm:text-[11px]">
                          <Play className="h-2 w-2 fill-current sm:h-2.5 sm:w-2.5" />
                          {post.isVideoReady
                            ? formatDuration(post.videoDurationMs)
                            : '동영상 준비 중'}
                        </span>
                      </>
                    )}
                  </div>
                )}

                <div className={`flex min-w-0 flex-1 flex-col ${isCompact ? 'sm:p-4' : 'sm:p-5'}`}>
                  <div
                    className={`mb-1.5 flex items-center justify-between gap-2 text-[11px] text-gray-500 sm:text-xs ${
                      isCompact ? 'sm:mb-2.5' : 'sm:mb-3'
                    }`}
                  >
                    <div className="flex min-w-0 items-center gap-1.5 sm:gap-2">
                      <div className="relative flex h-4 w-4 shrink-0 items-center justify-center overflow-hidden rounded-full border border-gray-200 bg-gray-100 sm:h-6 sm:w-6">
                        {post.authorPictureUrl ? (
                          <Image
                            src={avatarSrc(post.authorPictureUrl)}
                            alt={displayAuthor}
                            fill
                            sizes="24px"
                            className="object-cover"
                          />
                        ) : (
                          <User className="h-2.5 w-2.5 text-gray-500 sm:h-3.5 sm:w-3.5" />
                        )}
                      </div>
                      <span className="truncate font-medium text-gray-800">{displayAuthor}</span>
                    </div>
                    <span
                      className={`shrink-0 truncate rounded-md border border-indigo-100/80 bg-indigo-50/50 px-1.5 py-0.5 font-mono text-[10px] font-medium text-indigo-700 sm:text-[11px] ${
                        isCompact
                          ? 'max-w-[92px] sm:max-w-[104px]'
                          : 'max-w-[92px] sm:max-w-[130px]'
                      }`}
                    >
                      @{post.blogSlug}
                    </span>
                  </div>

                  <h2
                    className={`mb-1 line-clamp-2 break-keep text-[15px] font-bold leading-snug tracking-tight text-gray-900 transition-colors group-hover:text-indigo-600 ${
                      isCompact ? 'sm:mb-1.5 sm:text-base' : 'sm:mb-2 sm:text-lg'
                    }`}
                  >
                    {post.title}
                  </h2>

                  {summaryText && (
                    <p
                      className={`mb-2.5 break-keep text-xs leading-relaxed text-gray-600 ${
                        isCompact ? 'sm:mb-4 sm:text-xs' : 'sm:mb-5 sm:text-sm'
                      } ${hasMediaBanner ? 'line-clamp-2' : 'line-clamp-3'}`}
                    >
                      {summaryText}
                    </p>
                  )}

                  <div
                    className={`mt-auto flex items-center justify-between text-[11px] text-gray-400 sm:border-t sm:border-gray-100 sm:text-xs ${
                      isCompact ? 'sm:pt-3' : 'sm:pt-3.5'
                    }`}
                  >
                    <span>{post.publishedAt ? formatPostDate(post.publishedAt) : ''}</span>
                    <div className="flex items-center gap-3 text-gray-500">
                      <span
                        className="inline-flex items-center gap-1"
                        aria-label={`좋아요 ${post.likeCount}개`}
                      >
                        <Heart className="h-3.5 w-3.5" />
                        {post.likeCount}
                      </span>
                      <span
                        className="inline-flex items-center gap-1"
                        aria-label={`댓글 ${post.commentCount}개`}
                      >
                        <MessageCircle className="h-3.5 w-3.5" />
                        {post.commentCount}
                      </span>
                    </div>
                  </div>
                </div>
              </Link>
            );
          })}
        </div>
      )}
    </section>
  );
}
