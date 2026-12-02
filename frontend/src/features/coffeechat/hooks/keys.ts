import { CoffeeChatListFilter } from '../types';

export const coffeeChatKeys = {
  all: ['coffeechat'] as const,
  unreadCount: () => [...coffeeChatKeys.all, 'unread-count'] as const,
  list: (filter: CoffeeChatListFilter) => [...coffeeChatKeys.all, 'list', filter] as const,
  detail: (sessionId: string) => [...coffeeChatKeys.all, 'detail', sessionId] as const,
  messages: (sessionId: string) => [...coffeeChatKeys.all, 'messages', sessionId] as const,
};
