'use client';

import { Button } from '@/shared/ui/button';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/shared/ui/dialog';
import { Label } from '@/shared/ui/label';
import { Textarea } from '@/shared/ui/textarea';
import { Check, CheckCircle2, Copy, ExternalLink, Film, Folder, Loader2 } from 'lucide-react';
import Link from 'next/link';
import { useState } from 'react';
import { PostView } from '../../../types';

const SUMMARY_MAX_LENGTH = 300;

interface PublishPostDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  mode: 'PUBLISH' | 'REPUBLISH';
  blogSlug: string;
  title: string;
  categoryName: string;
  hasVideo: boolean;
  autoSummaryPreview: string;
  summary: string;
  onSummaryChange: (value: string) => void;
  isSubmitting: boolean;
  error: string | null;
  publishedPost: PostView | null;
  onConfirm: () => void;
}

/**
 * 게시글 출간 전 요약문·분류 확인 단계와 출간 직후 완료 안내 단계를 제공하는 다이얼로그입니다.
 * 브라우저 기본 alert 대신 출간 결과를 명확히 안내하고 발행된 글 확인·링크 복사를 지원합니다.
 */
export default function PublishPostDialog({
  open,
  onOpenChange,
  mode,
  blogSlug,
  title,
  categoryName,
  hasVideo,
  autoSummaryPreview,
  summary,
  onSummaryChange,
  isSubmitting,
  error,
  publishedPost,
  onConfirm,
}: PublishPostDialogProps) {
  const [copied, setCopied] = useState(false);

  const postPath = publishedPost ? `/@${blogSlug}/${publishedPost.slug}` : '';

  const handleCopyLink = async () => {
    if (!postPath) return;
    try {
      await navigator.clipboard.writeText(`${window.location.origin}${postPath}`);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch {
      // 클립보드 권한이 거부된 환경에서는 무시합니다.
    }
  };

  if (publishedPost) {
    return (
      <Dialog open={open} onOpenChange={onOpenChange}>
        <DialogContent className="sm:max-w-md">
          <div className="flex flex-col items-center pt-2 text-center">
            <div className="mb-3 flex h-12 w-12 items-center justify-center rounded-full bg-green-50 text-green-600">
              <CheckCircle2 className="h-7 w-7" />
            </div>
            <DialogHeader className="items-center text-center">
              <DialogTitle className="text-xl">글이 발행되었습니다</DialogTitle>
              <DialogDescription className="mt-1 break-keep">
                독자들이 지금 바로 블로그와 홈 피드에서 글을 읽을 수 있습니다.
              </DialogDescription>
            </DialogHeader>
          </div>

          <div className="min-w-0 overflow-hidden rounded-xl border border-gray-200 bg-gray-50/80 p-4">
            <p className="truncate text-sm font-semibold text-gray-900">{publishedPost.title}</p>
            <div className="mt-2.5 flex min-w-0 items-center gap-2">
              <span className="min-w-0 flex-1 truncate font-mono text-xs text-gray-500">
                {postPath}
              </span>
              <button
                type="button"
                onClick={handleCopyLink}
                className="inline-flex shrink-0 items-center gap-1 rounded-lg border border-gray-200 bg-white px-2.5 py-1 text-xs font-medium text-gray-700 transition hover:bg-gray-100"
              >
                {copied ? (
                  <>
                    <Check className="h-3.5 w-3.5 text-green-600" />
                    <span className="text-green-700">복사됨</span>
                  </>
                ) : (
                  <>
                    <Copy className="h-3.5 w-3.5 text-gray-500" />
                    <span>주소 복사</span>
                  </>
                )}
              </button>
            </div>
          </div>

          <DialogFooter className="mt-1 sm:justify-between">
            <Button asChild variant="outline" className="w-full sm:w-auto">
              <Link href="/dashboard/posts">글 관리로 이동</Link>
            </Button>
            <Button
              asChild
              className="w-full bg-indigo-600 text-white hover:bg-indigo-700 sm:w-auto"
            >
              <Link href={postPath}>
                발행된 글 보러가기
                <ExternalLink className="h-4 w-4" />
              </Link>
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    );
  }

  return (
    <Dialog open={open} onOpenChange={(next) => !isSubmitting && onOpenChange(next)}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>{mode === 'REPUBLISH' ? '글 다시 공개하기' : '글 출간하기'}</DialogTitle>
          <DialogDescription>
            홈 피드와 블로그 목록에 표시될 정보를 확인한 뒤 발행해 주세요.
          </DialogDescription>
        </DialogHeader>

        <div className="min-w-0 space-y-4 py-1">
          <div className="min-w-0 overflow-hidden rounded-xl border border-gray-100 bg-gray-50/80 px-4 py-3">
            <p className="truncate text-sm font-semibold text-gray-900">{title}</p>
            <div className="mt-2 flex flex-wrap items-center gap-2 text-xs text-gray-500">
              <span className="inline-flex items-center gap-1 rounded-md bg-white px-2 py-0.5 font-medium text-gray-700 ring-1 ring-gray-200">
                <Folder className="h-3 w-3 text-gray-400" />
                {categoryName}
              </span>
              {hasVideo && (
                <span className="inline-flex items-center gap-1 rounded-md bg-indigo-50 px-2 py-0.5 font-medium text-indigo-700">
                  <Film className="h-3 w-3" />
                  동영상 첨부됨
                </span>
              )}
            </div>
          </div>

          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <Label htmlFor="post-summary-input" className="text-sm font-medium text-gray-800">
                글 요약 (선택)
              </Label>
              <span className="text-xs text-gray-400">
                {summary.length} / {SUMMARY_MAX_LENGTH}
              </span>
            </div>
            <Textarea
              id="post-summary-input"
              rows={3}
              maxLength={SUMMARY_MAX_LENGTH}
              value={summary}
              onChange={(event) => onSummaryChange(event.target.value)}
              disabled={isSubmitting}
              placeholder={
                autoSummaryPreview
                  ? `비워 두면 본문 앞부분이 자동 요약됩니다: "${autoSummaryPreview}"`
                  : '비워 두면 본문 앞부분에서 자동으로 요약문을 생성합니다.'
              }
              className="resize-none text-sm"
            />
          </div>

          {error && (
            <div className="rounded-lg border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-600">
              {error}
            </div>
          )}
        </div>

        <DialogFooter>
          <Button
            type="button"
            variant="outline"
            disabled={isSubmitting}
            onClick={() => onOpenChange(false)}
          >
            취소
          </Button>
          <Button
            type="button"
            disabled={isSubmitting}
            onClick={onConfirm}
            className="bg-indigo-600 text-white hover:bg-indigo-700"
          >
            {isSubmitting && <Loader2 className="h-4 w-4 animate-spin" />}
            {isSubmitting
              ? mode === 'REPUBLISH'
                ? '공개 중...'
                : '출간 중...'
              : mode === 'REPUBLISH'
                ? '다시 공개하기'
                : '출간하기'}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
