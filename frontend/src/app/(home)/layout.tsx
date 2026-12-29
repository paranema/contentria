import Footer from '@/app/_components/Footer';
import ScrollToTopButton from '@/app/_components/ScrollToTopButton';
import HomeHeader from '@/app/(home)/_components/header/HomeHeader';
import PlatformVisitTracker from '@/features/analytics/components/PlatformVisitTracker';
import { Metadata } from 'next';

const HOME_DESCRIPTION =
  '매일 업데이트되는 GitHub 트렌드와 개발 뉴스, 테크 기업 채용 지도, 그리고 글·영상·1:1 커피챗 블로그를 한곳에서 만나는 플랫폼 Contentria(컨텐트리아)입니다.';

// openGraph는 Next.js Metadata에서 얕은 병합(shallow merge)되므로 여기서 재선언하면
// 루트 layout의 openGraph 및 app/opengraph-image.tsx(og:image)가 덮어씌워져 사라집니다.
export const metadata: Metadata = {
  title: {
    absolute: 'Contentria - 기술 트렌드 · 테크 채용 · 블로그 플랫폼',
  },
  description: HOME_DESCRIPTION,
  alternates: {
    canonical: 'https://www.contentria.com',
  },
};

export default function HomeLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="flex min-h-[100dvh] flex-col overflow-x-clip bg-white antialiased">
      <PlatformVisitTracker />
      <HomeHeader />
      <main className="w-full min-w-0 flex-1">{children}</main>
      <Footer />
      <ScrollToTopButton />
    </div>
  );
}
