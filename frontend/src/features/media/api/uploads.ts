'use server';

import { ActionResult, toActionError } from '@/shared/api/actionResult';
import apiServer from '@/shared/api/apiServer';
import {
  AiThumbnailQuota,
  GenerateAiThumbnailRequest,
  GeneratedAiThumbnail,
  ImageView,
  PreparedImageUpload,
  PreparedVideoUpload,
  PrepareUploadRequest,
} from '../types';

async function attempt<T>(call: () => Promise<T>): Promise<ActionResult<T>> {
  try {
    return { success: true, data: await call() };
  } catch (error) {
    return toActionError(error);
  }
}

/** 단일 이미지 업로드용 서명된 URL을 발급받습니다. (media 01-rules 흐름 1) */
export async function prepareImageUploadAction(
  request: PrepareUploadRequest
): Promise<ActionResult<PreparedImageUpload>> {
  return attempt(() => apiServer.post<PreparedImageUpload>('/api/media/uploads', request));
}

/** 스토리지에 업로드된 이미지의 유효성을 검증하고 사용 가능 상태로 확정합니다. (media 01-rules 흐름 2) */
export async function completeImageUploadAction(mediaId: string): Promise<ActionResult<ImageView>> {
  return attempt(() =>
    apiServer.post<ImageView>(`/api/media/${encodeURIComponent(mediaId)}/complete`, {})
  );
}

/** 게시글 첨부 동영상 업로드용 서명된 URL을 발급받습니다. (media 01-rules 흐름 V1) */
export async function prepareVideoUploadAction(
  request: PrepareUploadRequest
): Promise<ActionResult<PreparedVideoUpload>> {
  return attempt(() => apiServer.post<PreparedVideoUpload>('/api/media/videos/uploads', request));
}

/** 회원의 당일(KST) AI 썸네일 생성 잔여 횟수를 조회합니다. */
export async function getAiThumbnailQuotaAction(): Promise<ActionResult<AiThumbnailQuota>> {
  return attempt(() => apiServer.get<AiThumbnailQuota>('/api/media/thumbnails/ai/quota'));
}

/** 글 제목과 요약을 바탕으로 AI 대표 썸네일을 생성해 R2에 저장하고 공개 URL을 반환합니다. */
export async function generateAiThumbnailAction(
  request: GenerateAiThumbnailRequest
): Promise<ActionResult<GeneratedAiThumbnail>> {
  return attempt(() => apiServer.post<GeneratedAiThumbnail>('/api/media/thumbnails/ai', request));
}
