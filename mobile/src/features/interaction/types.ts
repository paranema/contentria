export interface InteractionCounts {
  likes: Record<string, number>;
  comments: Record<string, number>;
  subscribers: Record<string, number>;
}

export interface SubscribedBlog {
  blogId: string;
  slug: string;
  subscribedAt: string;
}

export interface SubscriptionStatus {
  subscribed: boolean;
}

export interface LikedPosts {
  postIds: string[];
}

export interface CommentView {
  commentId: string;
  parentId: string | null;
  commenterId: string | null;
  body: string;
  edited: boolean;
  removed: boolean;
  createdAt: string;
  replies: CommentView[];
}

export interface CommentPage {
  comments: CommentView[];
  nextCursor: string | null;
}

export interface CommentAuthor {
  displayName: string;
  pictureUrl: string | null;
}
