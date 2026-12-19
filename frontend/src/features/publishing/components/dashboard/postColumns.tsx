'use client';

import { ActionResult } from '@/shared/api/actionResult';
import { Badge } from '@/shared/ui/badge';
import { Button } from '@/shared/ui/button';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/shared/ui/dialog';
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/shared/ui/dropdown-menu';
import { ColumnDef } from '@tanstack/react-table';
import { format, formatDistanceToNow, isToday } from 'date-fns';
import { ko } from 'date-fns/locale';
import {
  Download,
  Edit,
  ExternalLink,
  Eye,
  EyeOff,
  Loader2,
  Lock,
  MoreHorizontal,
  Send,
  Trash,
} from 'lucide-react';
import Link from 'next/link';
import { useEffect, useState, useTransition } from 'react';
import {
  deletePostAction,
  getMyPostAction,
  hidePostAction,
  publishPostAction,
  republishPostAction,
} from '../../api/posts';
import { publishingErrorMessage } from '../../errors';
import { downloadPostExport, formatExportNotice } from '../../markdown/exportPost';
import { formatPostSummary } from '../../markdown/summary';
import { PostListItem, PostStatus } from '../../types';

const formatDate = (dateString: string) => {
  const date = new Date(dateString);
  if (isToday(date)) {
    return formatDistanceToNow(date, { addSuffix: true, locale: ko });
  }
  return format(date, 'yyyy. MM. dd.');
};

const STATUS_BADGES: Record<PostStatus, { label: string; className: string }> = {
  PUBLISHED: {
    label: '발행됨',
    className: 'border-green-200 bg-green-50 text-green-700 hover:bg-green-50',
  },
  DRAFT: {
    label: '임시저장',
    className: 'border-gray-200 bg-gray-100 text-gray-600 hover:bg-gray-100',
  },
  PRIVATE: {
    label: '비공개',
    className: 'border-amber-200 bg-amber-50 text-amber-700 hover:bg-amber-50',
  },
};

/** 게시글의 현재 상태에 따라 소유자가 수행할 수 있는 작업 메뉴와 삭제 확인 다이얼로그를 렌더링합니다. */
function PostActions({ post }: { post: PostListItem }) {
  const [isPending, startTransition] = useTransition();
  const [isDownloading, setIsDownloading] = useState(false);
  const [isDeleteOpen, setIsDeleteOpen] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [noticeMessage, setNoticeMessage] = useState<string | null>(null);
  const isBusy = isPending || isDownloading;

  // 삭제 성공으로 행이 언마운트될 때 Radix Dialog가 body에 남긴 pointer-events: none이 고착되지 않도록 정리합니다.
  useEffect(() => {
    return () => {
      if (document.body.style.pointerEvents === 'none') {
        document.body.style.pointerEvents = '';
      }
    };
  }, []);

  const run = (action: () => Promise<ActionResult<unknown>>, onDone?: () => void) => {
    startTransition(async () => {
      const result = await action();
      if (!result.success) {
        setErrorMessage(
          publishingErrorMessage(result.error) ?? '요청을 처리하지 못했습니다. 다시 시도해 주세요.'
        );
        return;
      }
      onDone?.();
    });
  };

  const handleDownload = async () => {
    if (isBusy) return;
    setIsDownloading(true);
    try {
      const result = await getMyPostAction(post.postId);
      if (!result.success) {
        setErrorMessage(
          publishingErrorMessage(result.error) ??
            '게시글을 불러오지 못했습니다. 다시 시도해 주세요.'
        );
        return;
      }
      const exported = await downloadPostExport(result.data);
      const notice = formatExportNotice(exported);
      if (notice) {
        setNoticeMessage(notice);
      }
    } catch {
      setErrorMessage('글 다운로드 중 오류가 발생했습니다. 다시 시도해 주세요.');
    } finally {
      setIsDownloading(false);
    }
  };

  return (
    <>
      <div className="flex items-center justify-end gap-1">
        {post.status === 'PUBLISHED' && (
          <Button
            asChild
            variant="ghost"
            size="icon"
            className="h-8 w-8 text-gray-400 hover:text-indigo-600"
          >
            <Link
              href={`/@${post.blogSlug}/${post.slug}`}
              target="_blank"
              aria-label="발행된 글 새 탭에서 보기"
              title="발행된 글 보기"
            >
              <ExternalLink className="h-4 w-4" />
            </Link>
          </Button>
        )}

        <DropdownMenu modal={false}>
          <DropdownMenuTrigger asChild>
            <Button variant="ghost" className="h-8 w-8 p-0 text-gray-500" disabled={isBusy}>
              <span className="sr-only">작업 메뉴 열기</span>
              {isBusy ? (
                <Loader2 className="h-4 w-4 animate-spin" />
              ) : (
                <MoreHorizontal className="h-4 w-4" />
              )}
            </Button>
          </DropdownMenuTrigger>
          <DropdownMenuContent align="end" className="w-44 rounded-xl">
            <DropdownMenuItem asChild className="cursor-pointer">
              <Link href={`/dashboard/posts/${post.postId}`}>
                <Edit className="mr-2 h-4 w-4 text-gray-500" />
                수정하기
              </Link>
            </DropdownMenuItem>
            <DropdownMenuItem className="cursor-pointer" onClick={() => void handleDownload()}>
              <Download className="mr-2 h-4 w-4 text-gray-500" />글 다운로드
            </DropdownMenuItem>
            {post.status === 'PUBLISHED' && (
              <DropdownMenuItem asChild className="cursor-pointer">
                <Link href={`/@${post.blogSlug}/${post.slug}`} target="_blank">
                  <ExternalLink className="mr-2 h-4 w-4 text-gray-500" />
                  공개 글 보기
                </Link>
              </DropdownMenuItem>
            )}
            {post.status === 'DRAFT' && (
              <DropdownMenuItem
                className="cursor-pointer"
                onClick={() => run(() => publishPostAction(post.postId))}
              >
                <Send className="mr-2 h-4 w-4 text-gray-500" />
                바로 발행
              </DropdownMenuItem>
            )}
            {post.status === 'PUBLISHED' && (
              <DropdownMenuItem
                className="cursor-pointer"
                onClick={() => run(() => hidePostAction(post.postId))}
              >
                <EyeOff className="mr-2 h-4 w-4 text-gray-500" />
                비공개로 전환
              </DropdownMenuItem>
            )}
            {post.status === 'PRIVATE' && !post.hiddenByAdmin && (
              <DropdownMenuItem
                className="cursor-pointer"
                onClick={() => run(() => republishPostAction(post.postId))}
              >
                <Eye className="mr-2 h-4 w-4 text-gray-500" />
                다시 공개
              </DropdownMenuItem>
            )}
            {post.status === 'PRIVATE' && post.hiddenByAdmin && (
              <DropdownMenuItem disabled className="text-xs text-gray-400">
                <Lock className="mr-2 h-3.5 w-3.5 text-red-400" />
                관리자 비공개 (공개 제한)
              </DropdownMenuItem>
            )}

            <DropdownMenuSeparator />

            <DropdownMenuItem
              className="cursor-pointer text-red-600 focus:bg-red-50 focus:text-red-600"
              onSelect={() => setIsDeleteOpen(true)}
            >
              <Trash className="mr-2 h-4 w-4" />
              삭제
            </DropdownMenuItem>
          </DropdownMenuContent>
        </DropdownMenu>
      </div>

      {/* 삭제 확인 다이얼로그 */}
      <Dialog open={isDeleteOpen} onOpenChange={(open) => !isPending && setIsDeleteOpen(open)}>
        <DialogContent className="sm:max-w-sm">
          <DialogHeader>
            <DialogTitle>게시글을 삭제하시겠습니까?</DialogTitle>
            <DialogDescription className="break-keep">
              삭제한 게시글과 댓글 반응은 복구할 수 없습니다. 숨기고 싶다면 비공개 전환을 이용해
              주세요.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter className="mt-2">
            <Button
              type="button"
              variant="outline"
              disabled={isPending}
              onClick={() => setIsDeleteOpen(false)}
            >
              취소
            </Button>
            <Button
              type="button"
              variant="destructive"
              disabled={isPending}
              onClick={() =>
                run(
                  () => deletePostAction(post.postId),
                  () => setIsDeleteOpen(false)
                )
              }
            >
              {isPending && <Loader2 className="h-4 w-4 animate-spin" />}
              삭제하기
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* 작업 오류 안내 다이얼로그 */}
      <Dialog open={errorMessage !== null} onOpenChange={() => setErrorMessage(null)}>
        <DialogContent className="sm:max-w-sm">
          <DialogHeader>
            <DialogTitle>작업을 완료하지 못했습니다</DialogTitle>
            <DialogDescription className="break-keep">{errorMessage}</DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button type="button" onClick={() => setErrorMessage(null)}>
              확인
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* 다운로드 참고 안내 다이얼로그 */}
      <Dialog open={noticeMessage !== null} onOpenChange={() => setNoticeMessage(null)}>
        <DialogContent className="sm:max-w-sm">
          <DialogHeader>
            <DialogTitle>다운로드를 완료했습니다</DialogTitle>
            <DialogDescription className="break-keep">{noticeMessage}</DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button type="button" onClick={() => setNoticeMessage(null)}>
              확인
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </>
  );
}

export const postColumns: ColumnDef<PostListItem>[] = [
  {
    accessorKey: 'title',
    header: '글 제목',
    cell: ({ row }) => {
      const post = row.original;
      const summaryText = formatPostSummary(post.summary);
      return (
        <div className="min-w-0 max-w-md lg:max-w-lg">
          <Link
            href={`/dashboard/posts/${post.postId}`}
            className="block truncate text-sm font-semibold text-gray-900 transition-colors hover:text-indigo-600"
          >
            {post.title}
          </Link>
          {summaryText && <p className="mt-0.5 truncate text-xs text-gray-400">{summaryText}</p>}
        </div>
      );
    },
  },
  {
    accessorKey: 'status',
    header: '상태',
    cell: ({ row }) => {
      const post = row.original;
      if (post.status === 'PRIVATE' && post.hiddenByAdmin) {
        return (
          <Badge
            variant="secondary"
            className="shrink-0 border-red-200 bg-red-50 font-medium text-red-700 hover:bg-red-50"
          >
            관리자 비공개
          </Badge>
        );
      }
      const badge = STATUS_BADGES[post.status];
      return (
        <Badge variant="secondary" className={`shrink-0 font-medium ${badge.className}`}>
          {badge.label}
        </Badge>
      );
    },
  },
  {
    accessorKey: 'publishedAt',
    header: '발행일',
    cell: ({ row }) => {
      const publishedAt = row.original.publishedAt;
      return (
        <div className="whitespace-nowrap text-xs tabular-nums text-gray-500">
          {publishedAt ? formatDate(publishedAt) : '-'}
        </div>
      );
    },
  },
  {
    accessorKey: 'updatedAt',
    header: '최근 수정',
    cell: ({ row }) => (
      <div className="whitespace-nowrap text-xs tabular-nums text-gray-500">
        {formatDate(row.getValue('updatedAt') as string)}
      </div>
    ),
  },
  {
    id: 'actions',
    header: () => <div className="text-right">관리</div>,
    cell: ({ row }) => <PostActions post={row.original} />,
  },
];
