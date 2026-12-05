import { useQuery } from '@tanstack/react-query';
import { fetchInteractionCounts } from '../api/interactionApi';

export function useInteractionCounts(postIds: string[], blogIds: string[] = []) {
  const uniquePostIds = Array.from(new Set(postIds));
  const uniqueBlogIds = Array.from(new Set(blogIds));
  const enabled = uniquePostIds.length > 0 || uniqueBlogIds.length > 0;

  return useQuery({
    queryKey: ['interaction', 'counts', uniquePostIds, uniqueBlogIds],
    queryFn: () =>
      fetchInteractionCounts({
        postIds: uniquePostIds.length > 0 ? uniquePostIds : undefined,
        blogIds: uniqueBlogIds.length > 0 ? uniqueBlogIds : undefined,
      }),
    enabled,
  });
}
