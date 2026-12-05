import { apiDelete, apiGet, apiPost, apiPut } from '@/shared/api/client';
import { NotificationPage, PushPlatform, UnreadCount } from '../types';

export function fetchNotifications(cursor?: string | null): Promise<NotificationPage> {
  const params = new URLSearchParams();
  if (cursor) params.set('cursor', cursor);
  const query = params.toString();
  return apiGet<NotificationPage>(`/api/me/notifications${query ? `?${query}` : ''}`);
}

export function fetchUnreadNotificationCount(): Promise<UnreadCount> {
  return apiGet<UnreadCount>('/api/me/notifications/unread-count');
}

export function markNotificationRead(notificationId: string): Promise<void> {
  return apiPost<void>(`/api/me/notifications/${encodeURIComponent(notificationId)}/read`);
}

export function markAllNotificationsRead(): Promise<void> {
  return apiPost<void>('/api/me/notifications/read-all');
}

export function registerPushToken(token: string, platform: PushPlatform): Promise<void> {
  return apiPut<void>('/api/me/notifications/push-tokens', { token, platform });
}

export function unregisterPushToken(token: string): Promise<void> {
  const params = new URLSearchParams({ token });
  return apiDelete<void>(`/api/me/notifications/push-tokens?${params.toString()}`);
}
