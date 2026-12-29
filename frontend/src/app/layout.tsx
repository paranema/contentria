import type { Metadata } from 'next';
import localFont from 'next/font/local';
import NextTopLoader from 'nextjs-toploader';
import './globals.css';
import GlobalToast from '@/app/_components/GlobalToast';
import ReactQueryProvider from '@/shared/providers/ReactQueryProvider';
import { PublicConfigProvider } from '@/shared/providers/PublicConfigProvider';
import { readPublicConfig } from '@/shared/config/runtimeConfig';
import { getMyProfileOrNull } from '@/features/member/api/profile';
import { dehydrate, HydrationBoundary } from '@tanstack/react-query';
import { memberKeys } from '@/features/member/hooks/keys';
import { getQueryClient } from '@/shared/lib/getQueryClient';

const pretendard = localFont({
  src: '../../public/fonts/PretendardVariable.woff2',
  display: 'swap',
  weight: '45 920',
  variable: '--font-pretendard',
});

const SITE_DESCRIPTION =
  '매일 업데이트되는 GitHub 트렌드와 개발 뉴스, 테크 기업 채용 지도, 그리고 글·영상·1:1 커피챗 블로그를 한곳에서 만나는 플랫폼 Contentria(컨텐트리아)입니다.';

export const metadata: Metadata = {
  metadataBase: new URL('https://www.contentria.com'),
  title: {
    template: '%s | Contentria',
    default: 'Contentria - 기술 트렌드 · 테크 채용 · 블로그 플랫폼',
  },
  description: SITE_DESCRIPTION,
  alternates: {
    canonical: '/',
  },
  openGraph: {
    type: 'website',
    siteName: 'Contentria',
    title: 'Contentria - 기술 트렌드 · 테크 채용 · 블로그 플랫폼',
    description: SITE_DESCRIPTION,
    url: 'https://www.contentria.com/',
    locale: 'ko_KR',
  },
};

const WEBSITE_JSON_LD = {
  '@context': 'https://schema.org',
  '@type': 'WebSite',
  name: 'Contentria',
  alternateName: ['컨텐트리아', 'contentria.com'],
  url: 'https://www.contentria.com/',
  description: SITE_DESCRIPTION,
};

export default async function RootLayout({ children }: { children: React.ReactNode }) {
  const queryClient = getQueryClient();
  await queryClient.prefetchQuery({
    queryKey: memberKeys.profile(),
    queryFn: () => getMyProfileOrNull(),
  });

  const dehydratedState = dehydrate(queryClient);
  const publicConfig = readPublicConfig();

  return (
    <html lang="ko">
      <body className={`${pretendard.className} antialiased`}>
        <script
          type="application/ld+json"
          dangerouslySetInnerHTML={{ __html: JSON.stringify(WEBSITE_JSON_LD) }}
        />
        {/* 페이지 전환 시 이전 화면을 유지한 채 상단 진행 바만 표시합니다. */}
        <NextTopLoader color="#4f46e5" height={3} showSpinner={false} shadow={false} />
        <PublicConfigProvider config={publicConfig}>
          <ReactQueryProvider>
            <HydrationBoundary state={dehydratedState}>{children}</HydrationBoundary>
            <GlobalToast />
          </ReactQueryProvider>
        </PublicConfigProvider>
      </body>
    </html>
  );
}
