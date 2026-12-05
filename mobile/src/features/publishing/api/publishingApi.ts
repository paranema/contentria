import { apiGet } from '@/shared/api/client';
import { BlogView, CategoryTreeView, PostPage, PublishedTitle } from '../types';

const enc = encodeURIComponent;

export function fetchRecentPosts(page: number, hasVideo?: boolean): Promise<PostPage> {
  const params = new URLSearchParams({ page: String(page) });
  if (hasVideo) params.set('hasVideo', 'true');
  return apiGet<PostPage>(`/api/posts?${params.toString()}`);
}

export function fetchBlog(blogSlug: string): Promise<BlogView> {
  return apiGet<BlogView>(`/api/blogs/${enc(blogSlug)}`);
}

export function fetchCategoryTree(blogSlug: string): Promise<CategoryTreeView> {
  return apiGet<CategoryTreeView>(`/api/blogs/${enc(blogSlug)}/categories`);
}

export function fetchBlogPosts(
  blogSlug: string,
  page: number,
  categorySlug?: string | null
): Promise<PostPage> {
  const params = new URLSearchParams({ page: String(page) });
  if (categorySlug) params.set('category', categorySlug);
  return apiGet<PostPage>(`/api/blogs/${enc(blogSlug)}/posts?${params.toString()}`);
}

export function fetchPostTitles(ids: string[]): Promise<PublishedTitle[]> {
  if (ids.length === 0) return Promise.resolve([]);
  const unique = Array.from(new Set(ids)).slice(0, 100);
  const params = new URLSearchParams({ ids: unique.join(',') });
  return apiGet<PublishedTitle[]>(`/api/posts/titles?${params.toString()}`);
}
