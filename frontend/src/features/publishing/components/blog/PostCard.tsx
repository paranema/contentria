import Image from 'next/image';
import Link from 'next/link';
import { Film, Heart, MessageCircle, Play } from 'lucide-react';
import { formatPostDate } from '@/shared/lib/dateFormatUtil';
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

  return (
    <article className="py-6 first:pt-2">
      <Link
        href={`/@${blogSlug}/${post.slug}`}
        className="group flex flex-col-reverse gap-4 sm:flex-row sm:items-start sm:justify-between sm:gap-6"
      >
        <div className="min-w-0 flex-1">
          {categoryName && (
            <span className="mb-2 inline-block rounded-full bg-indigo-50 px-2.5 py-0.5 text-xs font-semibold text-indigo-600">
              {categoryName}
            </span>
          )}

          <h2 className="break-keep text-lg font-bold leading-snug tracking-tight text-gray-900 transition-colors group-hover:text-indigo-600 sm:text-xl">
            {post.title}
          </h2>

          <p className="mt-2 line-clamp-2 break-keep text-sm leading-relaxed text-gray-600">
            {post.summary}
          </p>

          <div className="mt-3.5 flex flex-wrap items-center gap-3 text-xs text-gray-400">
            {post.publishedAt && <span>{formatPostDate(post.publishedAt)}</span>}

            {counts && (
              <>
                <span className="text-gray-300">·</span>
                <span
                  className="inline-flex items-center gap-1 text-gray-500"
                  aria-label={`좋아요 ${counts.likes}개`}
                >
                  <Heart className="h-3.5 w-3.5" />
                  {counts.likes}
                </span>
                <span
                  className="inline-flex items-center gap-1 text-gray-500"
                  aria-label={`댓글 ${counts.comments}개`}
                >
                  <MessageCircle className="h-3.5 w-3.5" />
                  {counts.comments}
                </span>
              </>
            )}
          </div>
        </div>

        {hasMedia && media && (
          <div className="relative aspect-video w-full shrink-0 overflow-hidden rounded-xl border border-gray-200/80 bg-slate-900 sm:w-44 md:w-48">
            {media.thumbnailUrl ? (
              <Image
                src={media.thumbnailUrl}
                alt={post.title}
                fill
                sizes="(max-width: 640px) 100vw, 192px"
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
                <span className="absolute bottom-2 right-2 inline-flex items-center gap-1 rounded-md bg-black/75 px-1.5 py-0.5 font-mono text-[10px] font-medium text-white backdrop-blur-sm">
                  <Play className="h-2.5 w-2.5 fill-current" />
                  {media.isVideoReady ? formatDuration(media.videoDurationMs) : '준비 중'}
                </span>
              </>
            )}
          </div>
        )}
      </Link>
    </article>
  );
}
