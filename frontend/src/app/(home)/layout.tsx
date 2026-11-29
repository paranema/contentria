import Footer from '@/app/_components/Footer';
import HomeHeader from '@/app/(home)/_components/header/HomeHeader';
import { Metadata } from 'next';

export const metadata: Metadata = {
  title: {
    absolute: 'Contentria',
  },
  description:
    '마크다운 글쓰기, 코드 하이라이팅, 동영상 스트리밍과 방문 통계를 제공하는 블로그 플랫폼입니다.',
};

export default function HomeLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="grid min-h-[100dvh] grid-rows-[auto_1fr_auto] bg-white antialiased">
      <HomeHeader />
      <main className="w-full">{children}</main>
      <Footer />
    </div>
  );
}
