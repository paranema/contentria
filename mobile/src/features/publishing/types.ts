export interface BlogView {
  blogId: string;
  ownerId: string;
  slug: string;
  title: string;
  description: string | null;
}

export interface CategoryView {
  id: string;
  name: string;
  slug: string;
  parentId: string | null;
  displayOrder: number;
  postCount?: number;
}

export interface CategoryTreeView {
  blogId: string;
  version: number;
  categories: CategoryView[];
}

export type PostStatus = 'DRAFT' | 'PUBLISHED' | 'PRIVATE';

export interface PostListItem {
  postId: string;
  blogSlug: string;
  categoryId: string | null;
  title: string;
  summary: string;
  status: PostStatus;
  publishedAt: string | null;
  slug: string;
  updatedAt: string;
  authorId: string;
}

export interface PostPage {
  items: PostListItem[];
  page: number;
  totalItems: number;
  totalPages: number;
}

export interface PublishedTitle {
  postId: string;
  blogSlug: string;
  title: string;
  slug: string;
}
