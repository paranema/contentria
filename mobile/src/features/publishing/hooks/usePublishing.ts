import { useInfiniteQuery, useQuery } from '@tanstack/react-query';
import {
  fetchBlog,
  fetchBlogPosts,
  fetchCategoryTree,
  fetchPostTitles,
  fetchRecentPosts,
} from '../api/publishingApi';
import { PublishedTitle } from '../types';

export const publishingKeys = {
  recentPosts: (hasVideo?: boolean) => ['publishing', 'recentPosts', { hasVideo: !!hasVideo }] as const,
  blog: (blogSlug: string) => ['publishing', 'blog', blogSlug] as const,
  categories: (blogSlug: string) => ['publishing', 'categories', blogSlug] as const,
  blogPosts: (blogSlug: string, categorySlug?: string | null) =>
    ['publishing', 'blogPosts', blogSlug, categorySlug ?? null] as const,
  postTitles: (ids: string[]) => ['publishing', 'postTitles', [...ids].sort()] as const,
};

export function useRecentPosts(hasVideo?: boolean) {
  return useInfiniteQuery({
    queryKey: publishingKeys.recentPosts(hasVideo),
    queryFn: ({ pageParam }) => fetchRecentPosts(pageParam, hasVideo),
    initialPageParam: 0,
    getNextPageParam: (lastPage) =>
      lastPage.page + 1 < lastPage.totalPages ? lastPage.page + 1 : undefined,
  });
}

export function useBlog(blogSlug: string) {
  return useQuery({
    queryKey: publishingKeys.blog(blogSlug),
    queryFn: () => fetchBlog(blogSlug),
    enabled: Boolean(blogSlug),
  });
}

export function useCategoryTree(blogSlug: string) {
  return useQuery({
    queryKey: publishingKeys.categories(blogSlug),
    queryFn: () => fetchCategoryTree(blogSlug),
    enabled: Boolean(blogSlug),
  });
}

export function useBlogPosts(blogSlug: string, categorySlug?: string | null) {
  return useInfiniteQuery({
    queryKey: publishingKeys.blogPosts(blogSlug, categorySlug),
    queryFn: ({ pageParam }) => fetchBlogPosts(blogSlug, pageParam, categorySlug),
    initialPageParam: 0,
    getNextPageParam: (lastPage) =>
      lastPage.page + 1 < lastPage.totalPages ? lastPage.page + 1 : undefined,
    enabled: Boolean(blogSlug),
  });
}

export function usePostTitles(ids: string[]) {
  const uniqueIds = Array.from(new Set(ids.filter(Boolean)));
  return useQuery({
    queryKey: publishingKeys.postTitles(uniqueIds),
    queryFn: async (): Promise<Record<string, PublishedTitle>> => {
      const list = await fetchPostTitles(uniqueIds);
      const map: Record<string, PublishedTitle> = {};
      for (const item of list) {
        map[item.postId] = item;
      }
      return map;
    },
    enabled: uniqueIds.length > 0,
    staleTime: 60_000,
  });
}
