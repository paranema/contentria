'use client';

import { useQuery } from '@tanstack/react-query';
import { getCoffeeChatUnreadCount } from '../api/coffeeChat';
import { coffeeChatKeys } from './keys';

const POLL_MS = 60_000;
const STALE_MS = 30_000;

export function useCoffeeChatUnreadCount(enabled = true) {
  return useQuery({
    queryKey: coffeeChatKeys.unreadCount(),
    queryFn: async () => (await getCoffeeChatUnreadCount()) ?? 0,
    enabled,
    staleTime: STALE_MS,
    refetchInterval: POLL_MS,
    refetchOnWindowFocus: false,
  });
}
