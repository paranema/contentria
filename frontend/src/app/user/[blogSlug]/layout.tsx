import type { Metadata } from 'next';
import BlogHeader from '@/app/user/[blogSlug]/_components/BlogHeader';
import Footer from '@/app/_components/Footer';
import ScrollToTopButton from '@/app/_components/ScrollToTopButton';
import ScrollToTopOnRouteChange from '@/app/_components/ScrollToTopOnRouteChange';
import { notFound } from 'next/navigation';
import { getBlogLayoutData } from '../../_composition/blog';

interface BlogLayoutProps {
  children: React.ReactNode;
  sidebar: React.ReactNode;
  params: Promise<{ blogSlug: string }>;
}

export async function generateMetadata({ params }: BlogLayoutProps): Promise<Metadata> {
  const { blogSlug: rawSlug } = await params;
  const blogSlug = decodeURIComponent(rawSlug);
  const layout = await getBlogLayoutData(blogSlug);

  const title = layout?.blog.title || '블로그';
  const description = layout?.blog.description || 'Contentria 블로그입니다.';

  return {
    title,
    description,
    openGraph: {
      type: 'website',
      siteName: 'Contentria',
      locale: 'ko_KR',
      title,
      description,
      images: [{ url: '/opengraph-image', width: 1200, height: 630, alt: title }],
    },
    twitter: {
      card: 'summary_large_image',
      title,
      description,
      images: ['/opengraph-image'],
    },
  };
}

/**
 * 공개 블로그 공통 레이아웃입니다. 병렬 라우트(`@sidebar`) 슬롯을 `sidebar` prop으로 전달받아 함께 렌더링합니다.
 * 글 상세 화면에서는 `@sidebar/posts/[postSlug]` 슬롯이 null을 반환해 본문 중심 레이아웃으로 전환됩니다.
 */
export default async function BlogLayout({ children, sidebar, params }: BlogLayoutProps) {
  const { blogSlug: rawSlug } = await params;
  const blogSlug = decodeURIComponent(rawSlug);
  if (!(await getBlogLayoutData(blogSlug))) {
    notFound();
  }

  return (
    <div className="flex min-h-[100dvh] flex-col bg-white has-[[data-blog-sidebar]]:bg-gray-50/50">
      <ScrollToTopOnRouteChange />
      <BlogHeader blogSlug={blogSlug} />

      <div className="mx-auto flex w-full max-w-7xl flex-1 flex-col px-4 py-8 sm:px-6 lg:flex-row lg:gap-10 lg:py-10">
        {sidebar}

        <main className="min-w-0 flex-1">{children}</main>
      </div>

      <Footer />
      <ScrollToTopButton />
    </div>
  );
}
