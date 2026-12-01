import Link from 'next/link';
import { PATHS } from '@/shared/constants/paths';

export default function Footer() {
  return (
    <footer className="mt-auto border-t border-gray-200/80 bg-white py-8 md:py-6">
      <div className="mx-auto flex w-full max-w-[1440px] flex-col items-center justify-between gap-4 px-4 sm:px-6 md:flex-row lg:px-12">
        <div className="flex flex-col items-center gap-1 text-center md:items-start md:text-left">
          <p className="text-sm text-gray-500">
            © {new Date().getFullYear()} Contentria. All rights reserved.
          </p>
          <p className="text-xs text-gray-400">
            문의:{' '}
            <a
              href="mailto:help@contentria.com"
              className="transition-colors hover:text-indigo-600"
            >
              help@contentria.com
            </a>
          </p>
        </div>

        <div className="flex items-center gap-5 text-sm">
          <Link
            href={PATHS.POLICY_PRIVACY}
            target="_blank"
            rel="noopener noreferrer"
            className="font-bold text-gray-700 transition-colors hover:text-indigo-600"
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
