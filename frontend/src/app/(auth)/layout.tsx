import { Suspense } from 'react';
import RecaptchaWrapper from '@/features/member/components/RecaptchaWrapper';
import { PATHS } from '@/shared/constants/paths';
import { ArrowLeft } from 'lucide-react';
import Link from 'next/link';
import AuthBackButton, { AUTH_BACK_BUTTON_CLASS } from './_components/AuthBackButton';

export const metadata = {
  title: '인증',
  description: '로그인 및 회원가입 페이지',
};

export default function AuthLayout({ children }: { children: React.ReactNode }) {
  return (
    <RecaptchaWrapper>
      <main className="flex min-h-[100dvh] flex-col bg-gray-50">
        <div className="px-4 pt-4 sm:px-6 sm:pt-6">
          <Suspense
            fallback={
              <Link href={PATHS.HOME} className={AUTH_BACK_BUTTON_CLASS}>
                <ArrowLeft className="h-4 w-4" />
                <span>돌아가기</span>
              </Link>
            }
          >
            <AuthBackButton />
          </Suspense>
        </div>

        <div className="flex flex-1 flex-col items-center justify-center px-4 sm:px-6 lg:px-8">
          <div className="w-full max-w-md sm:-mt-12">{children}</div>
        </div>

        <div className="space-y-1.5 px-4 py-6 text-center text-sm text-gray-500">
          <p>
            계속 진행하면 Contentria의{' '}
            <Link
              href={PATHS.POLICY_PRIVACY}
              target="_blank"
              rel="noopener noreferrer"
              className="font-medium text-indigo-600 underline-offset-2 hover:text-indigo-500 hover:underline"
            >
              개인정보처리방침
            </Link>{' '}
            및{' '}
            <Link
              href={PATHS.POLICY_TERMS}
              target="_blank"
              rel="noopener noreferrer"
              className="font-medium text-indigo-600 underline-offset-2 hover:text-indigo-500 hover:underline"
            >
              서비스 이용약관
            </Link>
            에 동의하게 됩니다.
          </p>
          {/* reCAPTCHA 배지를 숨기는 대신 Google 정책이 요구하는 보호 문구를 표기합니다. (https://developers.google.com/recaptcha/docs/faq) */}
          <p className="text-xs text-gray-400">
            이 사이트는 reCAPTCHA로 보호되며 Google{' '}
            <a
              href="https://policies.google.com/privacy"
              target="_blank"
              rel="noreferrer"
              className="underline hover:text-gray-600"
            >
              개인정보처리방침
            </a>{' '}
            및{' '}
            <a
              href="https://policies.google.com/terms"
              target="_blank"
              rel="noreferrer"
              className="underline hover:text-gray-600"
            >
              서비스 약관
            </a>
            이 적용됩니다.
          </p>
        </div>
      </main>
    </RecaptchaWrapper>
  );
}
