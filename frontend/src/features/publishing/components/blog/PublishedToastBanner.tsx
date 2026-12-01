'use client';

import { useEffect, useState } from 'react';
import { CheckCircle2, X } from 'lucide-react';

/**
 * 글쓰기 화면에서 출간 직후 발행된 글 상세 화면으로 이동했을 때
 * 상단에 짧게 완료 알림을 표시하고 URL의 일회성 쿼리(`?published=1`)를 정리합니다.
 */
export default function PublishedToastBanner({ show }: { show: boolean }) {
  const [visible, setVisible] = useState(show);

  useEffect(() => {
    if (!show) return;
    setVisible(true);

    // 새로고침이나 링크 복사 시 일회성 쿼리가 남지 않도록 주소창 경로만 깔끔히 정리합니다.
    const url = new URL(window.location.href);
    if (url.searchParams.has('published')) {
      url.searchParams.delete('published');
      const cleanUrl = url.search ? `${url.pathname}${url.search}` : url.pathname;
      window.history.replaceState(null, '', cleanUrl);
    }

    const timer = setTimeout(() => setVisible(false), 3500);
    return () => clearTimeout(timer);
  }, [show]);

  if (!visible) return null;

  return (
    <div
      role="status"
      aria-live="polite"
      className="fixed left-1/2 top-20 z-50 flex -translate-x-1/2 items-center gap-2.5 whitespace-nowrap rounded-full border border-emerald-200/90 bg-white/95 py-2.5 pl-4 pr-3 text-sm font-semibold text-gray-900 shadow-xl backdrop-blur duration-200 animate-in fade-in-0 slide-in-from-top-2"
    >
      <CheckCircle2 className="h-4 w-4 shrink-0 text-emerald-600" />
      <span>글이 출간되었습니다.</span>
      <button
        type="button"
        onClick={() => setVisible(false)}
        aria-label="알림 닫기"
        className="ml-1 rounded-full p-1 text-gray-400 transition-colors hover:bg-gray-100 hover:text-gray-700"
      >
        <X className="h-3.5 w-3.5" />
      </button>
    </div>
  );
}
