import { apiGet } from '@/shared/api/client';
import { PostMediaPreview } from '../types';

export function fetchPostMediaPreviews(
  postIds: string[]
): Promise<Record<string, PostMediaPreview>> {
  const unique = Array.from(new Set(postIds));
  if (unique.length === 0) return Promise.resolve({});
  const ids = unique.map(encodeURIComponent).join(',');
  return apiGet<Record<string, PostMediaPreview>>(`/api/posts/media-previews?ids=${ids}`);
}
