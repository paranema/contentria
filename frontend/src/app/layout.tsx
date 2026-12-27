import type { Metadata } from 'next';
import localFont from 'next/font/local';
import NextTopLoader from 'nextjs-toploader';
import './globals.css';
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

export const metadata: Metadata = {
  metadataBase: new URL('https://www.contentria.com'),
  title: {
    template: '%s | Contentria',
    default: 'Contentria',
  },
  description:
    '글과 영상, 1:1 커피챗으로 생각을 기록하고 독자와 소통하는 블로그 플랫폼 Contentria(컨텐트리아)입니다.',
  openGraph: {
    type: 'website',
    siteName: 'Contentria',
    locale: 'ko_KR',
  },
};

const WEBSITE_JSON_LD = {
  '@context': 'https://schema.org',
  '@type': 'WebSite',
  name: 'Contentria',
  alternateName: ['컨텐트리아', 'contentria.com'],
  url: 'https://www.contentria.com/',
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
          </ReactQueryProvider>
        </PublicConfigProvider>
      </body>
    </html>
  );
}
