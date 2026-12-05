import { apiGet } from '@/shared/api/client';
import { BlogView, CategoryTreeView, PostPage } from '../types';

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
