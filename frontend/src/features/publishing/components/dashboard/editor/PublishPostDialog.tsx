'use client';

import { useEffect, useRef, useState } from 'react';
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
  Check,
  Film,
  Folder,
  ImagePlus,
  Loader2,
  RotateCcw,
  Send,
  SlidersHorizontal,
  Sparkles,
} from 'lucide-react';
import { POST_SUMMARY_MAX_LENGTH } from '../../../markdown/summary';

export type PublishDialogMode = 'PUBLISH' | 'REPUBLISH' | 'SETTINGS';

export interface AiThumbnailResult {
  imageUrl: string;
  remainingToday: number;
  dailyLimit: number;
}

export interface AiThumbnailQuotaInfo {
  remainingToday: number;
  dailyLimit: number;
  enabled: boolean;
}

export type AiThumbnailGenerator = (input: {
  title: string;
  summary?: string;
}) => Promise<AiThumbnailResult>;

export type AiThumbnailQuotaFetcher = () => Promise<AiThumbnailQuotaInfo | null>;

interface PublishPostDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  mode: PublishDialogMode;
  title: string;
  categoryName: string;
  hasVideo: boolean;
  thumbnailUrl: string | null;
  onThumbnailUrlChange: (url: string | null) => void;
  bodyImageUrls: string[];
  uploadImage: (file: File) => Promise<string>;
  generateAiThumbnail?: AiThumbnailGenerator;
  getAiThumbnailQuota?: AiThumbnailQuotaFetcher;
  customSummary: string;
  onCustomSummaryChange: (value: string) => void;
  derivedSummaryPreview: string;
  isSubmitting: boolean;
  error: string | null;
  onConfirm: () => void;
}

/**
 * 게시글 출간·재공개 확인 및 대표 썸네일·목록 요약문 설정 모달입니다.
 * 이미 발행된 글에서도 `SETTINGS` 모드로 열어 비공개 전환 없이 대표 썸네일과 요약문을 수정할 수 있습니다.
 */
export default function PublishPostDialog({
  open,
  onOpenChange,
  mode,
  title,
  categoryName,
  hasVideo,
  thumbnailUrl,
  onThumbnailUrlChange,
  bodyImageUrls,
  uploadImage,
  generateAiThumbnail,
  getAiThumbnailQuota,
  customSummary,
  onCustomSummaryChange,
  derivedSummaryPreview,
  isSubmitting,
  error,
  onConfirm,
}: PublishPostDialogProps) {
  const fileInputRef = useRef<HTMLInputElement>(null);
  const [isUploadingThumbnail, setIsUploadingThumbnail] = useState(false);
  const [isGeneratingAiThumbnail, setIsGeneratingAiThumbnail] = useState(false);
  const [aiQuota, setAiQuota] = useState<AiThumbnailQuotaInfo | null>(null);
  const [thumbnailUploadError, setThumbnailUploadError] = useState<string | null>(null);

  useEffect(() => {
    if (!open) {
      setIsUploadingThumbnail(false);
      setIsGeneratingAiThumbnail(false);
      setThumbnailUploadError(null);
      return;
    }
    if (!getAiThumbnailQuota) return;
    let active = true;
    getAiThumbnailQuota()
      .then((quota) => {
        if (active && quota) setAiQuota(quota);
      })
      .catch(() => {
        // 잔여 횟수 조회 실패 시에도 기본 업로드 UI는 정상 동작합니다.
      });
    return () => {
      active = false;
    };
  }, [open, getAiThumbnailQuota]);

  const isRepublish = mode === 'REPUBLISH';
  const isSettings = mode === 'SETTINGS';
  const isBusy = isSubmitting || isUploadingThumbnail || isGeneratingAiThumbnail;
  const canGenerateAi = Boolean(generateAiThumbnail) && (aiQuota?.enabled ?? true);
  const isAiExhausted = aiQuota !== null && aiQuota.remainingToday <= 0;
  const isTitleTooShortForAi = title.trim().length < 5;

  const hasCustomThumbnail = Boolean(thumbnailUrl);
  const autoBodyThumbnail = bodyImageUrls[0] ?? null;
  const effectivePreviewUrl = thumbnailUrl ?? (!hasVideo ? autoBodyThumbnail : null);
  const showBodyImagePicker =
    bodyImageUrls.length > 1 ||
    (bodyImageUrls.length === 1 &&
      (hasVideo || (hasCustomThumbnail && thumbnailUrl !== bodyImageUrls[0])));

  const trimmedSummary = customSummary.trim();
  const hasCustomSummary = trimmedSummary.length > 0;
  const isOverLimit = trimmedSummary.length > POST_SUMMARY_MAX_LENGTH;

  const dialogTitle = isSettings
    ? '출간 설정 수정'
    : isRepublish
      ? '이 글을 다시 공개할까요?'
      : '출간 설정 확인';

  const dialogDescription = isSettings
    ? '목록 카드와 공유 링크에 표시되는 대표 썸네일과 글 요약을 수정하고 저장합니다.'
    : isRepublish
      ? '대표 썸네일과 요약을 확인한 뒤 비공개 글을 다시 공개하고 해당 글 화면으로 이동합니다.'
      : '목록 카드에 표시될 대표 썸네일과 요약을 확인한 뒤 출간합니다. 출간하면 구독자에게 새 글 알림이 발송됩니다.';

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

  const handleFileChange = async (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;

    setThumbnailUploadError(null);
    setIsUploadingThumbnail(true);
    try {
      const uploadedUrl = await uploadImage(file);
      onThumbnailUrlChange(uploadedUrl);
    } catch (uploadErr) {
      setThumbnailUploadError(
        uploadErr instanceof Error
          ? uploadErr.message
          : '대표 썸네일 업로드에 실패했습니다. 잠시 후 다시 시도해 주세요.'
      );
    } finally {
      setIsUploadingThumbnail(false);
    }
  };

  const handleGenerateAiThumbnail = async () => {
    if (!generateAiThumbnail) return;
    setThumbnailUploadError(null);
    setIsGeneratingAiThumbnail(true);
    try {
      const summaryForAi = trimmedSummary || derivedSummaryPreview || undefined;
      const generated = await generateAiThumbnail({ title, summary: summaryForAi });
      onThumbnailUrlChange(generated.imageUrl);
      setAiQuota({
        remainingToday: generated.remainingToday,
        dailyLimit: generated.dailyLimit,
        enabled: true,
      });
    } catch (genErr) {
      setThumbnailUploadError(
        genErr instanceof Error
          ? genErr.message
          : 'AI 썸네일 생성에 실패했습니다. 잠시 후 다시 시도해 주세요.'
      );
    } finally {
      setIsGeneratingAiThumbnail(false);
    }
  };

  const thumbnailBadge = hasCustomThumbnail
    ? { label: '직접 지정', className: 'bg-indigo-50 text-indigo-600' }
    : hasVideo
      ? { label: '영상 포스터 자동 적용', className: 'bg-slate-100 text-slate-700' }
      : autoBodyThumbnail
        ? { label: '본문 이미지 자동 적용', className: 'bg-gray-100 text-gray-600' }
        : { label: '미지정 (텍스트 카드)', className: 'bg-gray-100 text-gray-500' };

  return (
    <Dialog open={open} onOpenChange={(next) => !isBusy && onOpenChange(next)}>
      <DialogContent className="max-h-[90dvh] overflow-y-auto sm:max-w-lg">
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

          {/* 대표 썸네일 설정 */}
          <div className="space-y-2.5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <span className="text-xs font-semibold text-gray-800">대표 썸네일</span>
                <span
                  className={`rounded-full px-2 py-0.5 text-[11px] font-semibold ${thumbnailBadge.className}`}
                >
                  {thumbnailBadge.label}
                </span>
              </div>

              {hasCustomThumbnail && (
                <button
                  type="button"
                  disabled={isBusy}
                  onClick={() => {
                    setThumbnailUploadError(null);
                    onThumbnailUrlChange(null);
                  }}
                  className="inline-flex items-center gap-1 text-xs font-medium text-gray-500 transition-colors hover:text-gray-800 disabled:opacity-50"
                >
                  <RotateCcw className="h-3 w-3" />
                  자동 추출로 되돌리기
                </button>
              )}
            </div>

            <input
              ref={fileInputRef}
              type="file"
              accept="image/jpeg,image/png,image/webp,image/gif"
              onChange={handleFileChange}
              className="hidden"
            />

            <div className="flex flex-col gap-3 rounded-xl border border-gray-200/90 bg-gray-50/50 p-3 sm:flex-row sm:items-center">
              <div className="relative aspect-video w-full shrink-0 overflow-hidden rounded-lg border border-gray-200/80 bg-white sm:w-44">
                {effectivePreviewUrl ? (
                  // 로컬 스토리지·R2 도메인 모두 즉시 미리볼 수 있도록 네이티브 img를 사용합니다.
                  // eslint-disable-next-line @next/next/no-img-element
                  <img
                    src={effectivePreviewUrl}
                    alt="대표 썸네일 미리보기"
                    className="h-full w-full object-cover"
                  />
                ) : hasVideo ? (
                  <div className="flex h-full w-full flex-col items-center justify-center gap-1 bg-gradient-to-br from-slate-800 to-slate-900 px-3 text-center text-slate-300">
                    <Film className="h-5 w-5 text-indigo-300" />
                    <span className="text-[11px] font-medium">영상 포스터 자동 적용</span>
                  </div>
                ) : (
                  <button
                    type="button"
                    disabled={isBusy}
                    onClick={() => fileInputRef.current?.click()}
                    className="flex h-full w-full flex-col items-center justify-center gap-1 text-gray-400 transition-colors hover:bg-gray-50 hover:text-indigo-600 disabled:opacity-50"
                  >
                    <ImagePlus className="h-5 w-5" />
                    <span className="text-[11px] font-medium">썸네일 추가</span>
                  </button>
                )}

                {(isUploadingThumbnail || isGeneratingAiThumbnail) && (
                  <div className="absolute inset-0 flex flex-col items-center justify-center gap-1 bg-black/50 text-white backdrop-blur-[1px]">
                    <Loader2 className="h-5 w-5 animate-spin" />
                    {isGeneratingAiThumbnail && (
                      <span className="text-[11px] font-medium">AI 생성 중...</span>
                    )}
                  </div>
                )}
              </div>

              <div className="min-w-0 flex-1 space-y-2">
                <p className="break-keep text-xs leading-relaxed text-gray-600">
                  {hasCustomThumbnail
                    ? hasVideo
                      ? '직접 지정한 이미지가 영상 포스터보다 우선하여 목록 카드와 공유 링크에 표시됩니다.'
                      : '직접 지정한 이미지가 목록 카드와 공유 링크에 표시됩니다(글 본문 상단에는 중복 노출되지 않습니다).'
                    : hasVideo
                      ? '별도로 지정하지 않으면 변환 완료된 영상의 포스터가 대표 썸네일로 사용됩니다.'
                      : autoBodyThumbnail
                        ? '별도로 지정하지 않으면 본문 첫 번째 이미지가 대표 썸네일로 자동 사용됩니다.'
                        : '지정하지 않으면 썸네일 없는 깔끔한 텍스트 아티클 카드로 표시됩니다.'}
                </p>

                <div className="flex flex-wrap items-center gap-2">
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    disabled={isBusy}
                    onClick={() => fileInputRef.current?.click()}
                    className="h-8 rounded-lg border-gray-200 bg-white text-xs text-gray-700 hover:border-indigo-200 hover:text-indigo-600"
                  >
                    {isUploadingThumbnail ? (
                      <Loader2 className="h-3.5 w-3.5 animate-spin" />
                    ) : (
                      <ImagePlus className="h-3.5 w-3.5" />
                    )}
                    {isUploadingThumbnail
                      ? '업로드 중...'
                      : hasCustomThumbnail
                        ? '다른 이미지 업로드'
                        : '새 이미지 업로드'}
                  </Button>
                  {canGenerateAi && (
                    <Button
                      type="button"
                      variant="outline"
                      size="sm"
                      disabled={isBusy || isAiExhausted || isTitleTooShortForAi}
                      onClick={handleGenerateAiThumbnail}
                      title={
                        isTitleTooShortForAi
                          ? '제목을 5자 이상 입력해 주세요.'
                          : isAiExhausted
                            ? '오늘 AI 썸네일 생성 횟수를 모두 사용했습니다.'
                            : '글 제목과 요약을 바탕으로 AI 썸네일을 자동 생성합니다.'
                      }
                      className="h-8 rounded-lg border-indigo-200 bg-indigo-50/70 text-xs font-medium text-indigo-700 hover:border-indigo-300 hover:bg-indigo-100/70 hover:text-indigo-800 disabled:border-gray-200 disabled:bg-gray-100 disabled:text-gray-400"
                    >
                      {isGeneratingAiThumbnail ? (
                        <Loader2 className="h-3.5 w-3.5 animate-spin" />
                      ) : (
                        <Sparkles className="h-3.5 w-3.5" />
                      )}
                      {isGeneratingAiThumbnail
                        ? 'AI 생성 중...'
                        : aiQuota
                          ? `AI 썸네일 생성 (${aiQuota.remainingToday}/${aiQuota.dailyLimit})`
                          : 'AI 썸네일 생성'}
                    </Button>
                  )}
                </div>
                <p className="text-[11px] text-gray-400">
                  JPEG, PNG, WebP, GIF · 10MB 이하
                  {canGenerateAi && aiQuota ? ` · AI 생성 일 ${aiQuota.dailyLimit}회 제한` : ''}
                </p>
              </div>
            </div>

            {showBodyImagePicker && (
              <div className="space-y-1.5 pt-0.5">
                <p className="text-[11px] font-medium text-gray-500">본문 이미지에서 바로 선택</p>
                <div className="flex gap-2 overflow-x-auto pb-1">
                  {bodyImageUrls.map((url, index) => {
                    const isSelected = thumbnailUrl === url;
                    return (
                      <button
                        key={url}
                        type="button"
                        disabled={isBusy}
                        onClick={() => {
                          setThumbnailUploadError(null);
                          onThumbnailUrlChange(isSelected ? null : url);
                        }}
                        aria-label={`본문 이미지 ${index + 1} 선택`}
                        className={`relative aspect-video w-20 shrink-0 overflow-hidden rounded-lg border transition ${
                          isSelected
                            ? 'border-indigo-600 ring-2 ring-indigo-600/30'
                            : 'border-gray-200 opacity-80 hover:border-indigo-300 hover:opacity-100'
                        }`}
                      >
                        {/* eslint-disable-next-line @next/next/no-img-element */}
                        <img
                          src={url}
                          alt={`본문 이미지 ${index + 1}`}
                          className="h-full w-full object-cover"
                        />
                        {isSelected && (
                          <span className="absolute right-1 top-1 flex h-4 w-4 items-center justify-center rounded-full bg-indigo-600 text-white shadow-sm">
                            <Check className="h-2.5 w-2.5" />
                          </span>
                        )}
                      </button>
                    );
                  })}
                </div>
              </div>
            )}

            {thumbnailUploadError && (
              <p className="text-xs font-medium text-red-600">{thumbnailUploadError}</p>
            )}
          </div>

          {/* 글 요약 설정 */}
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
                  disabled={isBusy}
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
                    disabled={isBusy}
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
              disabled={isBusy}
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
            disabled={isBusy}
            onClick={() => onOpenChange(false)}
          >
            취소
          </Button>
          <Button
            type="button"
            disabled={isBusy || isOverLimit}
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
