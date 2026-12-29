'use client';

import { useRouter } from 'next/navigation';
import { PATHS } from '@/shared/constants/paths';

export default function NotFoundBackButton() {
  const router = useRouter();

  const handleBack = () => {
    if (window.history.length > 1) {
      router.back();
      return;
    }
    router.push(PATHS.HOME);
  };

  return (
    <button
      type="button"
      onClick={handleBack}
      className="inline-flex items-center justify-center rounded-lg border border-gray-200 bg-white px-5 py-2.5 text-sm font-semibold text-gray-700 transition-colors hover:bg-gray-50 hover:text-gray-900"
    >
      이전 페이지
    </button>
  );
}
