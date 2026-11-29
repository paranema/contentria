'use server';

import { ApiError } from '@/shared/api/apiError';
import apiServer from '@/shared/api/apiServer';
import { cache } from 'react';
import { PostMediaPreview, PostVideo } from '../types';

const enc = encodeURIComponent;

/**
 * 발행된 게시글에 첨부된 동영상 정보를 조회하며, 동영상이 없으면 null을 반환합니다. (media 01-rules 흐름 V4)
 */
export const getPostVideo = cache(async (postId: string): Promise<PostVideo | null> => {
  try {
    return await apiServer.get<PostVideo>(`/api/posts/${enc(postId)}/video`, {
      requireAuth: false,
    });
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) return null;
    throw error;
  }
});

/**
 * 공개 게시글 ID 목록(최대 100개)의 대표 썸네일(영상 포스터 우선, 없으면 본문 이미지)과
 * 동영상 상태·재생 시간 정보를 일괄 조회합니다.
 */
export async function getPostMediaPreviews(
  postIds: string[]
): Promise<Record<string, PostMediaPreview>> {
  const ids = [...new Set(postIds)];
  if (ids.length === 0) return {};
  return apiServer.get<Record<string, PostMediaPreview>>(
    `/api/posts/media-previews?ids=${ids.map(enc).join(',')}`,
    { requireAuth: false }
  );
}
