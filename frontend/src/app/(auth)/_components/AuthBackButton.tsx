'use client';

import Link from 'next/link';
import { useRouter, useSearchParams } from 'next/navigation';
import { ArrowLeft } from 'lucide-react';
import { PATHS } from '@/shared/constants/paths';
import { sanitizeInternalRedirect } from '@/shared/lib/authRedirect';

export const AUTH_BACK_BUTTON_CLASS =
  'inline-flex items-center gap-1.5 rounded-lg px-2.5 py-1.5 text-sm font-medium text-gray-500 transition-colors hover:bg-gray-200/60 hover:text-gray-900';

/**
 * 로그인·회원가입·비밀번호 찾기 레이아웃 상단의 복귀 버튼입니다.
 * 1. `?redirect=` 쿼리에 유효한 내부 경로(예: 읽고 있던 게시글·블로그)가 있으면 해당 화면으로 곧장 돌아갑니다.
 * 2. `?redirect=`가 없을 때는 동일 출처의 비인증 화면에서 이동해 온 히스토리가 있으면 이전 화면으로 돌아가고, 없으면 홈(`/`)으로 이동합니다.
 */
export default function AuthBackButton() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const redirectTarget = sanitizeInternalRedirect(searchParams.get('redirect'));

  if (redirectTarget) {
    return (
      <Link href={redirectTarget} className={AUTH_BACK_BUTTON_CLASS}>
        <ArrowLeft className="h-4 w-4" />
        <span>돌아가기</span>
      </Link>
    );
  }

  const handleBack = () => {
    if (typeof window !== 'undefined' && window.history.length > 1 && document.referrer) {
      try {
        const referrerUrl = new URL(document.referrer);
        if (
          referrerUrl.origin === window.location.origin &&
          sanitizeInternalRedirect(referrerUrl.pathname) !== null
        ) {
          router.back();
          return;
        }
      } catch {
        // 비정상 Referrer인 경우 안전하게 홈으로 이동합니다.
      }
    }
    router.push(PATHS.HOME);
  };

  return (
    <button type="button" onClick={handleBack} className={AUTH_BACK_BUTTON_CLASS}>
      <ArrowLeft className="h-4 w-4" />
      <span>돌아가기</span>
    </button>
  );
}
