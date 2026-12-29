import Image from 'next/image';
import Link from 'next/link';
import ContentriaMascot from '@/app/_components/ContentriaMascot';
import Footer from '@/app/_components/Footer';
import NotFoundBackButton from '@/app/_components/NotFoundBackButton';
import { PATHS } from '@/shared/constants/paths';

const QUICK_LINKS = [
  { href: PATHS.TRENDS, label: 'GitHub 트렌드' },
  { href: PATHS.NEWS, label: '개발 뉴스' },
  { href: PATHS.JOBS, label: '테크 채용' },
  { href: PATHS.OFFICIAL_BLOG, label: '공지사항' },
] as const;

export default function NotFound() {
  return (
    <div className="flex min-h-[100dvh] flex-col bg-white antialiased">
      <header className="border-b border-gray-200/80 bg-white/95 backdrop-blur">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6">
          <Link href={PATHS.HOME} className="flex shrink-0 items-center gap-2.5">
            <Image
              src="/contentria-icon.png"
              alt=""
              width={28}
              height={28}
              priority
              className="h-7 w-7 object-contain"
            />
            <span className="whitespace-nowrap text-xl font-bold tracking-tight text-gray-900">
              Contentria
            </span>
          </Link>
        </div>
      </header>

      <main className="flex flex-1 items-center justify-center px-4 py-14 sm:px-6 sm:py-20">
        <div className="flex w-full max-w-md flex-col items-center text-center">
          <div className="animate-mascot-float mb-5">
            <ContentriaMascot className="h-32 w-36 sm:h-36 sm:w-40" />
          </div>

          <p className="mb-1.5 font-mono text-xs font-semibold tracking-widest text-indigo-600">
            404 NOT FOUND
          </p>

          <h1 className="mb-2.5 text-2xl font-bold tracking-tight text-gray-900 sm:text-3xl">
            페이지를 찾을 수 없습니다
          </h1>

          <p className="mb-7 text-sm leading-relaxed text-gray-500">
            요청하신 페이지가 삭제되었거나 주소가 변경되었을 수 있어요.
            <br className="hidden sm:inline" /> 입력한 주소를 다시 확인하거나 아래 메뉴로 이동해
            보세요.
          </p>

          <div className="mb-8 flex flex-wrap items-center justify-center gap-2.5">
            <Link
              href={PATHS.HOME}
              className="inline-flex items-center justify-center rounded-lg bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white shadow-sm transition-colors hover:bg-indigo-700"
            >
              홈으로 가기
            </Link>
            <NotFoundBackButton />
          </div>

          <div className="flex w-full flex-wrap items-center justify-center gap-2 border-t border-gray-100 pt-5">
            <span className="text-xs text-gray-400">바로가기</span>
            {QUICK_LINKS.map((item) => (
              <Link
                key={item.href}
                href={item.href}
                className="rounded-full border border-gray-200 bg-gray-50/80 px-3 py-1 text-xs font-medium text-gray-600 transition-colors hover:border-indigo-200 hover:bg-indigo-50/70 hover:text-indigo-700"
              >
                {item.label}
              </Link>
            ))}
          </div>
        </div>
      </main>

      <Footer />
    </div>
  );
}
