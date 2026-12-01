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
import { Film, Folder, Loader2, Send } from 'lucide-react';

interface PublishPostDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  mode: 'PUBLISH' | 'REPUBLISH';
  title: string;
  categoryName: string;
  hasVideo: boolean;
  isSubmitting: boolean;
  error: string | null;
  onConfirm: () => void;
}

/**
 * 게시글 출간 또는 재공개 직전 실수 클릭을 방지하는 경량 확인 모달입니다.
 * 확정 시 저장·공개 전환을 마친 뒤 곧바로 발행된 글 화면으로 이동합니다.
 */
export default function PublishPostDialog({
  open,
  onOpenChange,
  mode,
  title,
  categoryName,
  hasVideo,
  isSubmitting,
  error,
  onConfirm,
}: PublishPostDialogProps) {
  const isRepublish = mode === 'REPUBLISH';

  return (
    <Dialog open={open} onOpenChange={(next) => !isSubmitting && onOpenChange(next)}>
      <DialogContent className="sm:max-w-sm">
        <DialogHeader>
          <div className="mb-2 flex h-10 w-10 items-center justify-center rounded-xl bg-indigo-50 text-indigo-600">
            <Send className="h-4 w-4" />
          </div>
          <DialogTitle>
            {isRepublish ? '이 글을 다시 공개할까요?' : '이 글을 출간할까요?'}
          </DialogTitle>
          <DialogDescription className="break-keep pt-1 leading-relaxed">
            {isRepublish
              ? '비공개 상태인 글을 독자들이 다시 읽을 수 있도록 공개하고 해당 글 화면으로 이동합니다.'
              : '출간하면 블로그와 홈 피드에 공개되며 구독자에게 새 글 알림이 발송됩니다.'}
          </DialogDescription>
        </DialogHeader>

        <div className="min-w-0 space-y-3">
          <div className="min-w-0 overflow-hidden rounded-xl border border-gray-100 bg-gray-50/80 px-3.5 py-3">
            <p className="truncate text-sm font-semibold text-gray-900">{title}</p>
            <div className="mt-2 flex flex-wrap items-center gap-1.5 text-xs text-gray-500">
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

          {error && (
            <div className="rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-600">
              {error}
            </div>
          )}
        </div>

        <DialogFooter className="mt-1">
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
              ? isRepublish
                ? '공개 중...'
                : '출간 중...'
              : isRepublish
                ? '다시 공개하기'
                : '출간하기'}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
