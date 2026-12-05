import { useInfiniteQuery, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  acceptCoffeeChat,
  cancelCoffeeChat,
  completeCoffeeChat,
  declineCoffeeChat,
  fetchBlogCoffeeChatSetting,
  fetchCoffeeChatMessages,
  fetchCoffeeChatSession,
  fetchCoffeeChatUnreadCount,
  fetchMyCoffeeChats,
  markCoffeeChatRead,
  requestCoffeeChat,
  sendCoffeeChatMessage,
} from '../api/coffeeChatApi';
import { CoffeeChatListFilter } from '../types';

export const coffeeChatKeys = {
  all: ['coffeechat'] as const,
  list: (filter: CoffeeChatListFilter) => ['coffeechat', 'list', filter] as const,
  session: (sessionId: string) => ['coffeechat', 'session', sessionId] as const,
  messages: (sessionId: string) => ['coffeechat', 'messages', sessionId] as const,
  unreadCount: () => ['coffeechat', 'unreadCount'] as const,
  blogSetting: (blogSlug: string) => ['coffeechat', 'blogSetting', blogSlug] as const,
};

export function useMyCoffeeChats(filter: CoffeeChatListFilter, enabled: boolean) {
  return useInfiniteQuery({
    queryKey: coffeeChatKeys.list(filter),
    queryFn: ({ pageParam }) => fetchMyCoffeeChats(filter, pageParam),
    initialPageParam: null as string | null,
    getNextPageParam: (lastPage) => lastPage.nextCursor ?? undefined,
    enabled,
  });
}

export function useCoffeeChatSession(sessionId: string, enabled: boolean) {
  return useQuery({
    queryKey: coffeeChatKeys.session(sessionId),
    queryFn: () => fetchCoffeeChatSession(sessionId),
    enabled: Boolean(sessionId) && enabled,
    refetchInterval: 8_000,
  });
}

export function useCoffeeChatUnreadCount(enabled: boolean) {
  return useQuery({
    queryKey: coffeeChatKeys.unreadCount(),
    queryFn: async () => (await fetchCoffeeChatUnreadCount()).count,
    enabled,
    refetchInterval: 30_000,
  });
}

export function useBlogCoffeeChatSetting(blogSlug: string) {
  return useQuery({
    queryKey: coffeeChatKeys.blogSetting(blogSlug),
    queryFn: () => fetchBlogCoffeeChatSetting(blogSlug),
    enabled: Boolean(blogSlug),
  });
}

export function useRequestCoffeeChat(blogSlug: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      applicationMessage,
      originPostId,
    }: {
      applicationMessage: string;
      originPostId?: string | null;
    }) => requestCoffeeChat(blogSlug, applicationMessage, originPostId),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: coffeeChatKeys.blogSetting(blogSlug) });
      void queryClient.invalidateQueries({ queryKey: coffeeChatKeys.all });
    },
  });
}

export function useCoffeeChatMessages(sessionId: string, enabled: boolean, poll: boolean) {
  return useInfiniteQuery({
    queryKey: coffeeChatKeys.messages(sessionId),
    queryFn: ({ pageParam }) => fetchCoffeeChatMessages(sessionId, pageParam),
    initialPageParam: null as string | null,
    getNextPageParam: (lastPage) => lastPage.nextCursor ?? undefined,
    enabled: Boolean(sessionId) && enabled,
    refetchInterval: poll ? 4_000 : false,
  });
}

export function useCoffeeChatActions(sessionId: string) {
  const queryClient = useQueryClient();

  const invalidateSession = () => {
    void queryClient.invalidateQueries({ queryKey: coffeeChatKeys.session(sessionId) });
    void queryClient.invalidateQueries({ queryKey: coffeeChatKeys.messages(sessionId) });
    void queryClient.invalidateQueries({ queryKey: coffeeChatKeys.all });
  };

  const acceptMutation = useMutation({
    mutationFn: () => acceptCoffeeChat(sessionId),
    onSuccess: invalidateSession,
  });

  const declineMutation = useMutation({
    mutationFn: (reason?: string | null) => declineCoffeeChat(sessionId, reason),
    onSuccess: invalidateSession,
  });

  const cancelMutation = useMutation({
    mutationFn: () => cancelCoffeeChat(sessionId),
    onSuccess: invalidateSession,
  });

  const completeMutation = useMutation({
    mutationFn: () => completeCoffeeChat(sessionId),
    onSuccess: invalidateSession,
  });

  const readMutation = useMutation({
    mutationFn: () => markCoffeeChatRead(sessionId),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: coffeeChatKeys.unreadCount() });
      void queryClient.invalidateQueries({ queryKey: coffeeChatKeys.all });
    },
  });

  const sendMutation = useMutation({
    mutationFn: (body: string) => sendCoffeeChatMessage(sessionId, body),
    onSuccess: invalidateSession,
  });

  return {
    accept: acceptMutation.mutateAsync,
    decline: declineMutation.mutateAsync,
    cancel: cancelMutation.mutateAsync,
    complete: completeMutation.mutateAsync,
    markRead: readMutation.mutateAsync,
    sendMessage: sendMutation.mutateAsync,
    isMutating:
      acceptMutation.isPending ||
      declineMutation.isPending ||
      cancelMutation.isPending ||
      completeMutation.isPending,
    isSending: sendMutation.isPending,
  };
}
