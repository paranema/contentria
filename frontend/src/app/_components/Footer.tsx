import Link from 'next/link';
import { PATHS } from '@/shared/constants/paths';

export default function Footer() {
  return (
    <footer className="mt-auto border-t border-gray-200/80 bg-white py-5 sm:py-6">
      <div className="mx-auto flex w-full max-w-7xl flex-col items-center justify-between gap-3 px-4 sm:px-6 md:flex-row">
        <div className="flex flex-col items-center gap-0.5 text-center md:items-start md:text-left">
          <p className="text-xs text-gray-500 sm:text-[13px]">
            © {new Date().getFullYear()} Contentria. All rights reserved.
          </p>
          <p className="text-[11px] text-gray-400 sm:text-xs">
            문의:{' '}
            <a
              href="mailto:help@contentria.com"
              className="transition-colors hover:text-indigo-600"
            >
              help@contentria.com
            </a>
          </p>
        </div>

        <div className="flex items-center gap-3.5 text-xs sm:gap-5 sm:text-[13px]">
          <Link
            href={PATHS.OFFICIAL_BLOG}
            target="_blank"
            rel="noopener noreferrer"
            className="font-medium text-gray-600 transition-colors hover:text-indigo-600"
          >
            공지사항
          </Link>
          <span className="text-gray-200">|</span>
          <Link
            href={PATHS.POLICY_PRIVACY}
            target="_blank"
            rel="noopener noreferrer"
            className="font-semibold text-gray-700 transition-colors hover:text-indigo-600"
          >
            개인정보처리방침
          </Link>
          <span className="text-gray-200">|</span>
          <Link
            href={PATHS.POLICY_TERMS}
            target="_blank"
            rel="noopener noreferrer"
            className="font-medium text-gray-500 transition-colors hover:text-indigo-600"
          >
            서비스 이용약관
          </Link>
        </div>
      </div>
    </footer>
  );
}
