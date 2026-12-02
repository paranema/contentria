import { getActiveBlog } from '@/features/publishing/api/blogs';
import { getCategoryTree } from '@/features/publishing/api/categories';
import { getMyPost } from '@/features/publishing/api/posts';
import PostEditor from '../_components/PostEditor';
import { Metadata } from 'next';
import { notFound, redirect } from 'next/navigation';

interface EditPostPageProps {
  params: Promise<{
    postId: string;
  }>;
}

export async function generateMetadata(): Promise<Metadata> {
  return {
    title: '게시글 수정',
    description: '작성한 게시글을 수정합니다.',
  };
}

export default async function EditPostPage({ params }: EditPostPageProps) {
  const { postId } = await params;
  const [{ blogs, activeBlog }, post] = await Promise.all([getActiveBlog(), getMyPost(postId)]);

  if (!activeBlog) {
    redirect('/dashboard/welcome');
  }
  if (!post) {
    notFound();
  }

  // 다른 블로그에 속한 글을 수정하더라도 해당 글의 실제 소속 블로그 카테고리를 불러옵니다.
  const owningBlog = blogs.find((blog) => blog.blogId === post.blogId) ?? activeBlog;
  const tree = await getCategoryTree(owningBlog.slug);
  return (
    <PostEditor blogSlug={owningBlog.slug} categories={tree?.categories ?? []} initialData={post} />
  );
}
