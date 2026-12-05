import { apiGet, apiPost } from '@/shared/api/client';
import {
  BlogCoffeeChatSetting,
  CoffeeChatListFilter,
  CoffeeChatMessage,
  CoffeeChatMessagePage,
  CoffeeChatSessionItem,
  CoffeeChatSessionPage,
  CoffeeChatSessionSummary,
  CoffeeChatUnreadCount,
} from '../types';

const enc = encodeURIComponent;

export function fetchMyCoffeeChats(
  filter: CoffeeChatListFilter = 'ALL',
  cursor?: string | null
): Promise<CoffeeChatSessionPage> {
  const params = new URLSearchParams({ filter });
  if (cursor) params.set('cursor', cursor);
  return apiGet<CoffeeChatSessionPage>(`/api/me/coffee-chats?${params.toString()}`);
}

export function fetchCoffeeChatSession(sessionId: string): Promise<CoffeeChatSessionItem> {
  return apiGet<CoffeeChatSessionItem>(`/api/me/coffee-chats/${enc(sessionId)}`);
}

export function fetchCoffeeChatUnreadCount(): Promise<CoffeeChatUnreadCount> {
  return apiGet<CoffeeChatUnreadCount>('/api/me/coffee-chats/unread-count');
}

export function fetchBlogCoffeeChatSetting(blogSlug: string): Promise<BlogCoffeeChatSetting> {
  return apiGet<BlogCoffeeChatSetting>(`/api/blogs/${enc(blogSlug)}/coffee-chat-setting`);
}

export function requestCoffeeChat(
  blogSlug: string,
  applicationMessage: string,
  originPostId?: string | null
): Promise<CoffeeChatSessionSummary> {
  return apiPost<CoffeeChatSessionSummary>(`/api/blogs/${enc(blogSlug)}/coffee-chats`, {
    applicationMessage,
    originPostId: originPostId ?? null,
  });
}

export function acceptCoffeeChat(sessionId: string): Promise<CoffeeChatSessionSummary> {
  return apiPost<CoffeeChatSessionSummary>(`/api/me/coffee-chats/${enc(sessionId)}/accept`);
}

export function declineCoffeeChat(
  sessionId: string,
  reason?: string | null
): Promise<CoffeeChatSessionSummary> {
  return apiPost<CoffeeChatSessionSummary>(
    `/api/me/coffee-chats/${enc(sessionId)}/decline`,
    reason ? { reason } : {}
  );
}

export function cancelCoffeeChat(sessionId: string): Promise<CoffeeChatSessionSummary> {
  return apiPost<CoffeeChatSessionSummary>(`/api/me/coffee-chats/${enc(sessionId)}/cancel`);
}

export function completeCoffeeChat(sessionId: string): Promise<CoffeeChatSessionSummary> {
  return apiPost<CoffeeChatSessionSummary>(`/api/me/coffee-chats/${enc(sessionId)}/complete`);
}

export function markCoffeeChatRead(sessionId: string): Promise<void> {
  return apiPost<void>(`/api/me/coffee-chats/${enc(sessionId)}/read`);
}

export function fetchCoffeeChatMessages(
  sessionId: string,
  cursor?: string | null
): Promise<CoffeeChatMessagePage> {
  const params = new URLSearchParams();
  if (cursor) params.set('cursor', cursor);
  const query = params.toString();
  return apiGet<CoffeeChatMessagePage>(
    `/api/me/coffee-chats/${enc(sessionId)}/messages${query ? `?${query}` : ''}`
  );
}

export function sendCoffeeChatMessage(
  sessionId: string,
  body: string
): Promise<CoffeeChatMessage> {
  return apiPost<CoffeeChatMessage>(`/api/me/coffee-chats/${enc(sessionId)}/messages`, { body });
}
