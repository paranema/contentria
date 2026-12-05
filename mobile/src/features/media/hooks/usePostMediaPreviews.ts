import { useQuery } from '@tanstack/react-query';
import { fetchPostMediaPreviews } from '../api/mediaApi';

export function usePostMediaPreviews(postIds: string[]) {
  const unique = Array.from(new Set(postIds));

  return useQuery({
    queryKey: ['media', 'previews', unique],
    queryFn: () => fetchPostMediaPreviews(unique),
    enabled: unique.length > 0,
  });
}
