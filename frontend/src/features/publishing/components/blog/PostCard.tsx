import Image from 'next/image';
import Link from 'next/link';
import { ArrowRight, Film, Heart, MessageCircle, Play } from 'lucide-react';
import { formatPostDate } from '@/shared/lib/dateFormatUtil';
import { formatPostSummary } from '../../markdown/summary';
import { PostListItem } from '../../types';

export interface PostCardMedia {
  thumbnailUrl: string | null;
  hasVideo: boolean;
  isVideoReady: boolean;
  videoDurationMs: number | null;
}

interface PostCardProps {
  blogSlug: string;
  post: PostListItem;
  categoryName?: string;
  /** 페이지에서 조합해 전달하는 좋아요 및 댓글 수입니다. */
  counts?: { likes: number; comments: number };
  /** 페이지에서 조합해 전달하는 동영상·본문 이미지 미리보기 정보입니다. */
  media?: PostCardMedia;
}

function formatDuration(durationMs: number | null): string {
  if (!durationMs || durationMs <= 0) return '동영상';
  const totalSeconds = Math.max(1, Math.round(durationMs / 1000));
  const minutes = Math.floor(totalSeconds / 60);
  const seconds = totalSeconds % 60;
  return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`;
}

/** 블로그 글 목록에 표시되는 발행 글 아티클 카드입니다. */
export default function PostCard({ blogSlug, post, categoryName, counts, media }: PostCardProps) {
  const hasMedia = Boolean(media?.thumbnailUrl || media?.hasVideo);
  const summaryText = formatPostSummary(post.summary);

  return (
    <article>
      <Link
        href={`/@${blogSlug}/${post.slug}`}
        className="group block rounded-2xl border border-gray-200/80 bg-white p-4 shadow-sm transition duration-200 hover:-translate-y-0.5 hover:border-indigo-200/90 hover:shadow-md sm:p-5"
      >
        <div className="flex flex-col-reverse gap-3.5 sm:flex-row sm:items-start sm:justify-between sm:gap-5">
          <div className="min-w-0 flex-1">
            {(categoryName || post.publishedAt) && (
              <div className="mb-2 flex flex-wrap items-center gap-2 text-xs">
                {categoryName && (
                  <span className="inline-flex items-center rounded-full bg-indigo-50 px-2.5 py-0.5 font-semibold text-indigo-600">
                    {categoryName}
                  </span>
                )}
                {categoryName && post.publishedAt && (
                  <span className="text-gray-300" aria-hidden>
                    ·
                  </span>
                )}
                {post.publishedAt && (
                  <time dateTime={post.publishedAt} className="font-medium text-gray-400">
                    {formatPostDate(post.publishedAt)}
                  </time>
                )}
              </div>
            )}

            <h2 className="break-keep text-base font-bold leading-snug tracking-tight text-gray-900 transition-colors group-hover:text-indigo-600 sm:text-[17px]">
              {post.title}
            </h2>

            {summaryText && (
              <p className="mt-1.5 line-clamp-2 break-keep text-[13px] leading-relaxed text-gray-600">
                {summaryText}
              </p>
            )}
          </div>

          {hasMedia && media && (
            <div className="relative aspect-video w-full shrink-0 overflow-hidden rounded-xl border border-gray-200/80 bg-slate-100 sm:w-40 md:w-48">
              {media.thumbnailUrl ? (
                <Image
                  src={media.thumbnailUrl}
                  alt={post.title}
                  fill
                  sizes="(max-width: 640px) 100vw, 208px"
                  className="object-cover transition duration-300 group-hover:scale-[1.03]"
                />
              ) : (
                <div className="flex h-full w-full items-center justify-center bg-gradient-to-br from-slate-800 to-slate-900 text-slate-400">
                  <Film className="h-6 w-6" />
                </div>
              )}

              {media.hasVideo && (
                <>
                  <div className="pointer-events-none absolute inset-0 bg-gradient-to-t from-black/45 via-transparent to-transparent" />
                  {media.isVideoReady && (
                    <div className="pointer-events-none absolute inset-0 flex items-center justify-center">
                      <span className="flex h-9 w-9 items-center justify-center rounded-full bg-black/50 text-white backdrop-blur-sm transition duration-200 group-hover:scale-105 group-hover:bg-indigo-600/90">
                        <Play className="ml-0.5 h-4 w-4 fill-current" />
                      </span>
                    </div>
                  )}
                  <span className="absolute bottom-2 right-2 inline-flex items-center gap-1 rounded-md bg-black/75 px-1.5 py-0.5 font-mono text-[10px] font-medium text-white backdrop-blur-sm">
                    <Play className="h-2.5 w-2.5 fill-current" />
                    {media.isVideoReady ? formatDuration(media.videoDurationMs) : '준비 중'}
                  </span>
                </>
              )}
            </div>
          )}
        </div>

        <div className="mt-3.5 flex items-center justify-between border-t border-gray-100 pt-3 text-xs">
          <div className="flex items-center gap-3.5 text-gray-500">
            {counts && (
              <>
                <span
                  className="inline-flex items-center gap-1"
                  aria-label={`좋아요 ${counts.likes}개`}
                >
                  <Heart className="h-3.5 w-3.5 text-gray-400" />
                  {counts.likes}
                </span>
                <span
                  className="inline-flex items-center gap-1"
                  aria-label={`댓글 ${counts.comments}개`}
                >
                  <MessageCircle className="h-3.5 w-3.5 text-gray-400" />
                  {counts.comments}
                </span>
              </>
            )}
          </div>

          <span className="inline-flex items-center gap-1 font-semibold text-gray-400 transition-colors group-hover:text-indigo-600">
            글 읽기
            <ArrowRight className="h-3.5 w-3.5 transition-transform duration-200 group-hover:translate-x-0.5" />
          </span>
        </div>
      </Link>
    </article>
  );
}
