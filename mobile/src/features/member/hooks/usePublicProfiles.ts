import { useQuery } from '@tanstack/react-query';
import { fetchPublicProfiles } from '../api/memberApi';
import { PublicProfile } from '../types';

export const memberKeys = {
  publicProfiles: (ids: string[]) => ['member', 'publicProfiles', [...ids].sort()] as const,
};

export function usePublicProfiles(ids: string[]) {
  const uniqueIds = Array.from(new Set(ids.filter(Boolean)));
  return useQuery({
    queryKey: memberKeys.publicProfiles(uniqueIds),
    queryFn: async (): Promise<Record<string, PublicProfile>> => {
      const list = await fetchPublicProfiles(uniqueIds);
      const map: Record<string, PublicProfile> = {};
      for (const profile of list) {
        map[profile.accountId] = profile;
      }
      return map;
    },
    enabled: uniqueIds.length > 0,
    staleTime: 60_000,
  });
}
