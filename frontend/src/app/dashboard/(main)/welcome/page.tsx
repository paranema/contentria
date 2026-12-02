import { Metadata } from 'next';
import { redirect } from 'next/navigation';
import { getActiveBlog } from '@/features/publishing/api/blogs';
import CreateBlogWelcome from '@/features/publishing/components/dashboard/CreateBlogWelcome';
import { MAX_BLOGS_PER_MEMBER } from '@/features/publishing/types';

export const metadata: Metadata = {
  title: '새 블로그 개설 | 내 공간',
};

export default async function WelcomePage() {
  const { blogs } = await getActiveBlog();

  // 회원당 최대 블로그 개설 한도(3개)에 도달한 경우 통계 홈으로 이동시킵니다.
  if (blogs.length >= MAX_BLOGS_PER_MEMBER) {
    redirect('/dashboard');
  }

  const isAdditional = blogs.length > 0;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-gray-900">
          {isAdditional ? '새 블로그 추가 개설' : '나만의 블로그 시작하기'}
        </h1>
        <p className="mt-1 break-keep text-sm text-gray-500">
          {isAdditional
            ? `주제별로 분리된 새 블로그를 만듭니다. (현재 ${blogs.length}/${MAX_BLOGS_PER_MEMBER}개 운영 중)`
            : '고유한 주소와 이름을 정하면 바로 글을 쓸 수 있습니다.'}
        </p>
      </div>

      <CreateBlogWelcome existingCount={blogs.length} />
    </div>
  );
}
