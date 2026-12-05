export type NotificationKind =
  | 'NEW_POST'
  | 'COMMENT_ON_POST'
  | 'REPLY_TO_COMMENT'
  | 'COFFEE_CHAT_REQUESTED'
  | 'COFFEE_CHAT_ACCEPTED'
  | 'COFFEE_CHAT_DECLINED';

export interface NotificationView {
  notificationId: string;
  kind: NotificationKind;
  postId: string | null;
  blogId: string;
  commentId: string | null;
  actorId: string | null;
  coffeeChatId: string | null;
  createdAt: string;
  read: boolean;
}

export interface NotificationPage {
  notifications: NotificationView[];
  nextCursor: string | null;
}

export interface UnreadCount {
  count: number;
}

export type PushPlatform = 'IOS' | 'ANDROID';
