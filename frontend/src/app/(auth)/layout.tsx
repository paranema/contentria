import RecaptchaWrapper from '@/features/member/components/RecaptchaWrapper';

export const metadata = {
  title: '인증',
  description: '로그인 및 회원가입 페이지',
};

export default function AuthLayout({ children }: { children: React.ReactNode }) {
  return (
    <RecaptchaWrapper>
      <main className="flex min-h-[100dvh] flex-col bg-gray-50">
        <div className="flex flex-1 flex-col items-center justify-center px-4 sm:px-6 lg:px-8">
          <div className="w-full max-w-md sm:-mt-20">{children}</div>
        </div>

        <div className="space-y-1.5 px-4 py-6 text-center text-sm text-gray-500">
          <p>
            계속 진행하면 Contentria의{' '}
            <a href="/policy?tab=privacy" className="text-indigo-600 hover:text-indigo-500">
              개인정보처리방침
            </a>{' '}
            및{' '}
            <a href="/policy?tab=terms" className="text-indigo-600 hover:text-indigo-500">
              서비스 이용약관
            </a>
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
