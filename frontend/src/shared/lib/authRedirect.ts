const AUTH_ROUTE_PREFIXES = ['/login', '/signup', '/password'];

export const AUTH_REDIRECT_STORAGE_KEY = 'contentria:auth_redirect';

/**
 * 오픈 리다이렉트와 인증 화면 간 무한 루프를 방지하기 위해
 * 사이트 내부의 비인증 일반 경로(`/`로 시작하고 `//`가 아닌 경로)만 허용합니다.
 */
export function sanitizeInternalRedirect(raw: string | null | undefined): string | null {
  const trimmed = raw?.trim();
  if (!trimmed || !trimmed.startsWith('/') || trimmed.startsWith('//')) {
    return null;
  }
  const pathname = trimmed.split('?')[0]?.split('#')[0] ?? '';
  if (
    AUTH_ROUTE_PREFIXES.some((prefix) => pathname === prefix || pathname.startsWith(`${prefix}/`))
  ) {
    return null;
  }
  return trimmed;
}

/** 유효한 내부 복귀 경로가 있을 때만 `?redirect=` 쿼리를 덧붙여 반환합니다. */
export function withRedirectQuery(basePath: string, redirect: string | null | undefined): string {
  const safe = sanitizeInternalRedirect(redirect);
  if (!safe) return basePath;
  const separator = basePath.includes('?') ? '&' : '?';
  return `${basePath}${separator}redirect=${encodeURIComponent(safe)}`;
}
