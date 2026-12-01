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
import { Film, Folder, Loader2, RotateCcw, Send, SlidersHorizontal } from 'lucide-react';
import { POST_SUMMARY_MAX_LENGTH } from '../../../markdown/summary';

export type PublishDialogMode = 'PUBLISH' | 'REPUBLISH' | 'SETTINGS';

interface PublishPostDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  mode: PublishDialogMode;
  title: string;
  categoryName: string;
  hasVideo: boolean;
  customSummary: string;
  onCustomSummaryChange: (value: string) => void;
  derivedSummaryPreview: string;
  isSubmitting: boolean;
  error: string | null;
  onConfirm: () => void;
}

/**
 * 게시글 출간·재공개 확인 및 목록 요약문 설정 모달입니다.
 * 이미 발행된 글에서도 `SETTINGS` 모드로 열어 비공개 전환 없이 요약문을 수정할 수 있습니다.
 */
export default function PublishPostDialog({
  open,
  onOpenChange,
  mode,
  title,
  categoryName,
  hasVideo,
  customSummary,
  onCustomSummaryChange,
  derivedSummaryPreview,
  isSubmitting,
  error,
  onConfirm,
}: PublishPostDialogProps) {
  const isRepublish = mode === 'REPUBLISH';
  const isSettings = mode === 'SETTINGS';
  const trimmedSummary = customSummary.trim();
  const hasCustomSummary = trimmedSummary.length > 0;
  const isOverLimit = trimmedSummary.length > POST_SUMMARY_MAX_LENGTH;

  const dialogTitle = isSettings
    ? '출간 설정 수정'
    : isRepublish
      ? '이 글을 다시 공개할까요?'
      : '출간 설정 확인';

  const dialogDescription = isSettings
    ? '목록 카드와 검색 결과 설명에 표시되는 글 요약을 수정하고 저장합니다.'
    : isRepublish
      ? '비공개 상태인 글을 독자들이 다시 읽을 수 있도록 공개하고 해당 글 화면으로 이동합니다.'
      : '목록 카드에 표시될 요약을 확인한 뒤 출간합니다. 출간하면 구독자에게 새 글 알림이 발송됩니다.';

  const confirmLabel = isSubmitting
    ? isSettings
      ? '저장 중...'
      : isRepublish
        ? '공개 중...'
        : '출간 중...'
    : isSettings
      ? '설정 저장하기'
      : isRepublish
        ? '다시 공개하기'
        : '출간하기';

  return (
    <Dialog open={open} onOpenChange={(next) => !isSubmitting && onOpenChange(next)}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <div className="mb-2 flex h-10 w-10 items-center justify-center rounded-xl bg-indigo-50 text-indigo-600">
            {isSettings ? <SlidersHorizontal className="h-4 w-4" /> : <Send className="h-4 w-4" />}
          </div>
          <DialogTitle>{dialogTitle}</DialogTitle>
          <DialogDescription className="break-keep pt-1 leading-relaxed">
            {dialogDescription}
          </DialogDescription>
        </DialogHeader>

        <div className="min-w-0 space-y-4">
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

          <div className="space-y-2">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <label
                  htmlFor="post-custom-summary"
                  className="text-xs font-semibold text-gray-800"
                >
                  글 요약
                </label>
                <span
                  className={`rounded-full px-2 py-0.5 text-[11px] font-semibold ${
                    hasCustomSummary ? 'bg-indigo-50 text-indigo-600' : 'bg-gray-100 text-gray-600'
                  }`}
                >
                  {hasCustomSummary ? '직접 입력' : '본문 자동 추출'}
                </span>
              </div>

              {hasCustomSummary ? (
                <button
                  type="button"
                  disabled={isSubmitting}
                  onClick={() => onCustomSummaryChange('')}
                  className="inline-flex items-center gap-1 text-xs font-medium text-gray-500 transition-colors hover:text-gray-800 disabled:opacity-50"
                >
                  <RotateCcw className="h-3 w-3" />
                  자동 추출로 되돌리기
                </button>
              ) : (
                derivedSummaryPreview && (
                  <button
                    type="button"
                    disabled={isSubmitting}
                    onClick={() => onCustomSummaryChange(derivedSummaryPreview)}
                    className="text-xs font-medium text-indigo-600 transition-colors hover:text-indigo-700 disabled:opacity-50"
                  >
                    본문 요약 불러오기
                  </button>
                )
              )}
            </div>

            <textarea
              id="post-custom-summary"
              rows={3}
              value={customSummary}
              disabled={isSubmitting}
              onChange={(event) => onCustomSummaryChange(event.target.value)}
              placeholder={
                derivedSummaryPreview || '비워 두면 본문 앞부분에서 요약문을 자동으로 추출합니다.'
              }
              className={`w-full resize-none rounded-xl border bg-white px-3.5 py-2.5 text-sm leading-relaxed text-gray-900 placeholder:text-gray-400 focus:outline-none focus:ring-2 disabled:bg-gray-50 ${
                isOverLimit
                  ? 'border-red-300 focus:border-red-400 focus:ring-red-100'
                  : 'border-gray-200 focus:border-indigo-400 focus:ring-indigo-100'
              }`}
            />

            <div className="flex items-start justify-between gap-3 text-[11px] leading-relaxed">
              <p className={isOverLimit ? 'font-medium text-red-600' : 'break-keep text-gray-500'}>
                {isOverLimit
                  ? `글 요약은 최대 ${POST_SUMMARY_MAX_LENGTH}자까지 입력할 수 있습니다.`
                  : hasCustomSummary
                    ? '직접 입력한 요약문이 블로그 목록 카드와 검색 결과 설명에 우선 표시됩니다.'
                    : '비워 두면 본문 앞 150자에서 자동 추출되며, 이후 본문을 수정하면 함께 갱신됩니다.'}
              </p>
              <span
                className={`shrink-0 font-mono ${
                  isOverLimit ? 'font-semibold text-red-600' : 'text-gray-400'
                }`}
              >
                {trimmedSummary.length} / {POST_SUMMARY_MAX_LENGTH}
              </span>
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
            disabled={isSubmitting || isOverLimit}
            onClick={onConfirm}
            className="bg-indigo-600 text-white hover:bg-indigo-700"
          >
            {isSubmitting && <Loader2 className="h-4 w-4 animate-spin" />}
            {confirmLabel}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
