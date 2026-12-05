import { apiGet } from '@/shared/api/client';
import { InteractionCounts } from '../types';

export function fetchInteractionCounts(ids: {
  postIds?: string[];
  blogIds?: string[];
}): Promise<InteractionCounts> {
  const params = new URLSearchParams();
  if (ids.postIds?.length) params.set('postIds', ids.postIds.join(','));
  if (ids.blogIds?.length) params.set('blogIds', ids.blogIds.join(','));
  return apiGet<InteractionCounts>(`/api/interactions/counts?${params.toString()}`);
}
