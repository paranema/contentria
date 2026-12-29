'use client';

import { usePathname } from 'next/navigation';
import { useEffect, useRef } from 'react';

/**
 * sticky 헤더가 있는 레이아웃으로 클라이언트 라우팅할 때 Next.js가 자동 스크롤 초기화를
 * 건너뛰는 현상을 보정합니다. 해시 앵커 이동이나 브라우저 뒤로·앞으로 가기(popstate)는 존중합니다.
 */
export default function ScrollToTopOnRouteChange() {
  const pathname = usePathname();
  const isPopStateRef = useRef(false);

  useEffect(() => {
    const handlePopState = () => {
      isPopStateRef.current = true;
    };
    window.addEventListener('popstate', handlePopState);
    return () => window.removeEventListener('popstate', handlePopState);
  }, []);

  useEffect(() => {
    if (isPopStateRef.current) {
      isPopStateRef.current = false;
      return;
    }
    if (window.location.hash) {
      return;
    }
    window.scrollTo({ top: 0, left: 0, behavior: 'auto' });
  }, [pathname]);

  return null;
}
