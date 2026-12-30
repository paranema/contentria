'use client';

import { useEffect, useRef } from 'react';
import { usePathname } from 'next/navigation';
import { PATHS } from '@/shared/constants/paths';
import { recordVisitAction } from '../api/visits';
import { consumeVisitReferrer } from '../lib/referrer';

function resolvePageKey(pathname: string | null): string | null {
  if (!pathname) return null;
  if (pathname === PATHS.HOME) return 'home';
  if (pathname.startsWith(PATHS.TRENDS)) return 'trends';
  if (pathname.startsWith(PATHS.NEWS)) return 'news';
  if (pathname.startsWith(PATHS.BRIEFING)) return 'briefing';
  if (pathname.startsWith(PATHS.BILLS)) return 'bills';
  if (pathname.startsWith(PATHS.JOBS)) return 'jobs';
  return null;
}

/**
 * 홈·큐레이션·채용 등 플랫폼 주요 메뉴 진입 시 방문 기록을 서버로 전달합니다.
 * 동일 방문자·메뉴의 30분 이내 중복 방문은 백엔드에서 자동 제외됩니다.
 */
export default function PlatformVisitTracker() {
  const pathname = usePathname();
  const lastTrackedRef = useRef<string | null>(null);

  useEffect(() => {
    const pageKey = resolvePageKey(pathname);
    if (!pageKey || lastTrackedRef.current === pageKey) return;
    lastTrackedRef.current = pageKey;

    recordVisitAction({
      pageKey,
      referrer: consumeVisitReferrer(),
    });
  }, [pathname]);

  return null;
}
