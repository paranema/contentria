export type CoffeeChatAudience = 'ANYONE' | 'SUBSCRIBERS_ONLY';

export type CoffeeChatStatus =
  | 'PENDING'
  | 'ACTIVE'
  | 'COMPLETED'
  | 'DECLINED'
  | 'CANCELED'
  | 'EXPIRED';

export type CoffeeChatListFilter = 'ALL' | 'ACTIVE' | 'PENDING' | 'CLOSED';

export type CoffeeChatViewerRole = 'HOST' | 'GUEST';

export type CoffeeChatMessageKind = 'TEXT' | 'SYSTEM';

export interface BlogCoffeeChatSetting {
  blogId: string;
  blogSlug: string;
  ownerId: string;
  enabled: boolean;
  audience: CoffeeChatAudience;
  intro: string | null;
  openSessionId: string | null;
}

export interface CoffeeChatPartner {
  accountId: string;
  displayName: string;
  pictureUrl: string | null;
}

export interface CoffeeChatBlogBrief {
  blogId: string;
  slug: string;
  title: string;
}

export interface CoffeeChatPostBrief {
  postId: string;
  slug: string;
  title: string;
}

export interface CoffeeChatSessionItem {
  sessionId: string;
  viewerRole: CoffeeChatViewerRole;
  status: CoffeeChatStatus;
  pricingType: string;
  applicationMessage: string;
  declineReason: string | null;
  closedBy: string | null;
  expiresAt: string;
  acceptedAt: string | null;
  closedAt: string | null;
  hostLastReadAt: string | null;
  guestLastReadAt: string | null;
  lastMessageAt: string;
  lastMessagePreview: string | null;
  createdAt: string;
  unread: boolean;
  hostId: string;
  guestId: string;
  counterpart: CoffeeChatPartner;
  blog: CoffeeChatBlogBrief;
  originPost: CoffeeChatPostBrief | null;
}

export interface CoffeeChatSessionPage {
  items: CoffeeChatSessionItem[];
  nextCursor: string | null;
}

export interface CoffeeChatSessionSummary {
  sessionId: string;
  blogId: string;
  hostId: string;
  guestId: string;
  originPostId: string | null;
  status: CoffeeChatStatus;
  pricingType: string;
  applicationMessage: string;
  declineReason: string | null;
  closedBy: string | null;
  expiresAt: string;
  acceptedAt: string | null;
  closedAt: string | null;
  hostLastReadAt: string | null;
  guestLastReadAt: string | null;
  lastMessageAt: string;
  lastMessagePreview: string | null;
  createdAt: string;
  unread: boolean;
}

export interface CoffeeChatMessage {
  messageId: string;
  sessionId: string;
  senderId: string;
  kind: CoffeeChatMessageKind;
  body: string;
  createdAt: string;
}

export interface CoffeeChatMessagePage {
  messages: CoffeeChatMessage[];
  nextCursor: string | null;
}

export interface CoffeeChatUnreadCount {
  count: number;
}
