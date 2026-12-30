let hasConsumedInitialReferrer = false;

/**
 * Next.js 클라이언트 라우팅(SPA)에서는 `document.referrer`가 최초 진입 시점 값으로 고정됩니다.
 * 동일 탭의 첫 방문 기록에만 `document.referrer`를 사용하고, 이후 내부 페이지 이동은
 * 현재 사이트 출처(`window.location.origin`)로 기록해 외부 검색 유입이 중복 집계되지 않도록 보정합니다.
 */
export function consumeVisitReferrer(
  documentReferrer: string = typeof document !== 'undefined' ? document.referrer : '',
  currentOrigin: string = typeof window !== 'undefined' ? window.location.origin : ''
): string | null {
  if (!hasConsumedInitialReferrer) {
    hasConsumedInitialReferrer = true;
    const trimmed = documentReferrer.trim();
    return trimmed ? trimmed : null;
  }
  const trimmedOrigin = currentOrigin.trim();
  return trimmedOrigin ? trimmedOrigin : null;
}

/** 테스트 격리를 위해 탭 내 초기 유입 소비 상태를 초기화합니다. */
export function resetVisitReferrerState(): void {
  hasConsumedInitialReferrer = false;
}
