import { apiGet, apiPost } from '@/shared/api/client';
import { NotificationPage, UnreadCount } from '../types';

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
