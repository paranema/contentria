import { apiDelete, apiGet, apiPost, apiPut } from '@/shared/api/client';
import {
  CommentPage,
  CommentView,
  InteractionCounts,
  LikedPosts,
  SubscribedBlog,
  SubscriptionStatus,
} from '../types';

export function fetchInteractionCounts(params: {
  postIds?: string[];
  blogIds?: string[];
}): Promise<InteractionCounts> {
  const postIds = params.postIds ?? [];
  const blogIds = params.blogIds ?? [];
  if (postIds.length === 0 && blogIds.length === 0) {
    return Promise.resolve({ likes: {}, comments: {}, subscribers: {} });
  }
  const search = new URLSearchParams();
  if (postIds.length > 0) search.set('postIds', postIds.join(','));
  if (blogIds.length > 0) search.set('blogIds', blogIds.join(','));
  return apiGet<InteractionCounts>(`/api/interactions/counts?${search.toString()}`);
}

export function fetchMySubscriptions(): Promise<SubscribedBlog[]> {
  return apiGet<SubscribedBlog[]>('/api/me/subscriptions');
}

export function fetchIsSubscribed(blogSlug: string): Promise<SubscriptionStatus> {
  return apiGet<SubscriptionStatus>(`/api/me/subscriptions/${encodeURIComponent(blogSlug)}`);
}

export function subscribeBlog(blogSlug: string): Promise<void> {
  return apiPut<void>(`/api/blogs/${encodeURIComponent(blogSlug)}/subscription`);
}

export function unsubscribeBlog(blogSlug: string): Promise<void> {
  return apiDelete<void>(`/api/blogs/${encodeURIComponent(blogSlug)}/subscription`);
}

export function fetchMyLikes(postIds: string[]): Promise<LikedPosts> {
  if (postIds.length === 0) {
    return Promise.resolve({ postIds: [] });
  }
  const params = new URLSearchParams({ postIds: postIds.join(',') });
  return apiGet<LikedPosts>(`/api/me/likes?${params.toString()}`);
}

export function likePost(postId: string): Promise<void> {
  return apiPut<void>(`/api/posts/${encodeURIComponent(postId)}/like`);
}

export function unlikePost(postId: string): Promise<void> {
  return apiDelete<void>(`/api/posts/${encodeURIComponent(postId)}/like`);
}

export function fetchPostComments(postId: string, cursor?: string | null): Promise<CommentPage> {
  const params = new URLSearchParams();
  if (cursor) params.set('cursor', cursor);
  const query = params.toString();
  return apiGet<CommentPage>(
    `/api/posts/${encodeURIComponent(postId)}/comments${query ? `?${query}` : ''}`
  );
}

export function writeComment(
  postId: string,
  body: string,
  parentId?: string | null
): Promise<CommentView> {
  return apiPost<CommentView>(`/api/posts/${encodeURIComponent(postId)}/comments`, {
    body,
    parentId: parentId ?? null,
  });
}

export function deleteComment(commentId: string): Promise<void> {
  return apiDelete<void>(`/api/comments/${encodeURIComponent(commentId)}`);
}
