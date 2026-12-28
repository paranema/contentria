import { NextRequest, NextResponse } from 'next/server';
import { getApiBaseUrl } from './shared/api/apiBase';
import { ParsedCookie, parseSetCookie } from './shared/api/setCookie';
import { PATHS } from './shared/constants/paths';

/** 백엔드가 세션을 전달할 때 사용하는 쿠키 이름 목록입니다(백엔드 `SessionCookieNames` 대응). */
const SESSION_COOKIES: string[] = ['accessToken', 'refreshToken'];

/** 토큰 갱신 응답에서 추출해 브라우저 응답에 설정할 세션 쿠키 목록입니다. */
type RefreshedSession = ParsedCookie[];

// 동일한 리프레시 토큰으로 동시에 들어온 갱신 요청을 단일 백엔드 호출로 병합합니다.
// 병합 범위는 단일 Node.js 프로세스(파드 단위)이며, 파드 간 중복 방지는 인그레스 세션 고정(sticky session)과
// 백엔드의 유예 구간(grace window)에 위임합니다.
const inflightRefresh = new Map<string, Promise<RefreshedSession>>();

/** 갱신 직후 브라우저가 새 쿠키를 반영하기 전에 도착한 후속 병렬 요청(폴링 등)을 흡수하는 짧은 유예 캐시입니다. */
const REFRESH_GRACE_MS = 10_000;
const recentRefresh = new Map<string, { session: RefreshedSession; expiresAt: number }>();

function getRecentRefreshedSession(refreshToken: string): RefreshedSession | null {
  const now = Date.now();
  for (const [token, entry] of recentRefresh) {
    if (entry.expiresAt <= now) {
      recentRefresh.delete(token);
    }
  }
  const hit = recentRefresh.get(refreshToken);
  return hit && hit.expiresAt > now ? hit.session : null;
}

/**
 * 백엔드는 리프레시 토큰을 회전(rotation)한 뒤 응답 본문이 아닌 `Set-Cookie` 헤더로
 * 두 세션 쿠키를 내려줍니다(백엔드 `AuthController.refresh` 참조).
 */
async function fetchRefreshedSession(refreshToken: string): Promise<RefreshedSession> {
  const recent = getRecentRefreshedSession(refreshToken);
  if (recent) return recent;

  const existing = inflightRefresh.get(refreshToken);
  if (existing) return existing;

  const promise = (async (): Promise<RefreshedSession> => {
    const refreshResponse = await fetch(`${getApiBaseUrl()}/api/auth/refresh`, {
      method: 'POST',
      headers: { Cookie: `refreshToken=${refreshToken}` },
    });

    if (!refreshResponse.ok) {
      throw new Error('Refresh token invalid or expired');
    }
    const cookies = refreshResponse.headers
      .getSetCookie()
      .map(parseSetCookie)
      .filter(
        (cookie): cookie is ParsedCookie => cookie !== null && SESSION_COOKIES.includes(cookie.name)
      );
    if (cookies.length !== SESSION_COOKIES.length) {
      throw new Error('Refresh response is missing the session cookies');
    }
    recentRefresh.set(refreshToken, {
      session: cookies,
      expiresAt: Date.now() + REFRESH_GRACE_MS,
    });
    return cookies;
  })().finally(() => {
    inflightRefresh.delete(refreshToken);
  });

  inflightRefresh.set(refreshToken, promise);
  return promise;
}

/**
 * 기존 요청 쿠키(activeBlogSlug, 고정 세션 쿠키 등)를 유지하면서
 * 갱신된 세션 쿠키(accessToken, refreshToken)만 교체한 요청 헤더를 만듭니다.
 */
export function mergeRequestCookies(
  existingCookies: ReadonlyArray<{ name: string; value: string }>,
  session: RefreshedSession,
  originalHeaders: Headers
): Headers {
  const cookieMap = new Map<string, string>();
  for (const { name, value } of existingCookies) {
    cookieMap.set(name, value);
  }
  for (const { name, value } of session) {
    cookieMap.set(name, value);
  }

  const headers = new Headers(originalHeaders);
  const serialized = Array.from(cookieMap.entries())
    .map(([name, value]) => `${name}=${value}`)
    .join('; ');
  if (serialized) {
    headers.set('cookie', serialized);
  }
  return headers;
}

/** 만료 경계(시계 오차·네트워크 지연)에서 만료 직전 토큰을 선제 갱신하기 위한 여유 시간(초)입니다. */
const ACCESS_TOKEN_EXPIRY_SKEW_SECONDS = 5;

/**
 * JWT 페이로드의 `exp` 클레임만 가볍게 확인해 이미 만료되었거나 만료 임박 상태인지 판별합니다.
 * 서명 검증은 백엔드가 수행하며, 형식이 JWT가 아닌 값은 보수적으로 false를 반환합니다.
 */
export function isAccessTokenExpired(
  token: string,
  nowMs: number = Date.now(),
  skewSeconds: number = ACCESS_TOKEN_EXPIRY_SKEW_SECONDS
): boolean {
  const parts = token.split('.');
  if (parts.length !== 3) return false;
  try {
    const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
    const padded = base64.padEnd(Math.ceil(base64.length / 4) * 4, '=');
    const json = atob(padded);
    const payload = JSON.parse(json) as { exp?: unknown };
    if (typeof payload.exp !== 'number') return false;
    return payload.exp <= Math.floor(nowMs / 1000) + skewSeconds;
  } catch {
    return false;
  }
}

export default async function proxy(request: NextRequest) {
  console.log('[Proxy] executed for path:', request.nextUrl.pathname);

  const { pathname } = request.nextUrl;

  const accessToken = request.cookies.get('accessToken')?.value;
  const refreshToken = request.cookies.get('refreshToken')?.value;

  const isAuthPage = pathname.startsWith('/login') || pathname.startsWith('/signup');
  const isProtectedPage =
    pathname.startsWith('/dashboard') ||
    pathname.startsWith('/admin') ||
    pathname.startsWith('/coffee-chats');

  const isSessionExpired = request.nextUrl.searchParams.get('alert') === 'session_expired';

  if (isAuthPage) {
    if (isSessionExpired) {
      console.log('[Proxy] Session expired signal detected. Clearing cookies.');
      const response = NextResponse.next();
      response.cookies.delete('accessToken');
      response.cookies.delete('refreshToken');
      return response;
    }

    if (accessToken || refreshToken) {
      console.log('[Proxy] User already logged in. Redirecting to dashboard.');
      return NextResponse.redirect(new URL('/dashboard', request.url));
    }
    return NextResponse.next();
  }

  const needsRefresh = !accessToken || isAccessTokenExpired(accessToken);

  if (needsRefresh && refreshToken) {
    const refreshResult = await tryRefreshTokens(request, refreshToken);
    if (refreshResult.ok) {
      return refreshResult.response;
    }
    if (isProtectedPage) {
      return redirectToLogin(request, pathname);
    }
    return refreshResult.response;
  }

  if (isProtectedPage && needsRefresh) {
    console.log('[Proxy] No valid access token for protected page. Redirecting to login.');
    return redirectToLogin(request, pathname);
  }

  console.log('[Proxy] Completed checks. Proceeding to route handler.');
  return NextResponse.next();
}

async function tryRefreshTokens(
  request: NextRequest,
  refreshToken: string
): Promise<{ ok: boolean; response: NextResponse }> {
  console.log('[Proxy] accessToken expired. Attempting refresh.');

  try {
    const session = await fetchRefreshedSession(refreshToken);

    console.log('[Proxy] Refresh successful. Forwarding request with refreshed session.');
    const requestHeaders = mergeRequestCookies(request.cookies.getAll(), session, request.headers);
    const response = NextResponse.next({ request: { headers: requestHeaders } });
    session.forEach(({ name, value, ...options }) => response.cookies.set(name, value, options));
    return { ok: true, response };
  } catch (error) {
    console.error('[Proxy] Refresh failed. Clearing cookies.', error);
    const response = NextResponse.next();
    response.cookies.delete('accessToken');
    response.cookies.delete('refreshToken');
    return { ok: false, response };
  }
}

function redirectToLogin(request: NextRequest, fromPath: string) {
  const loginUrl = new URL(PATHS.LOGIN, request.url);
  loginUrl.searchParams.set('redirect', fromPath);

  const response = NextResponse.redirect(loginUrl);
  response.cookies.delete('accessToken');
  response.cookies.delete('refreshToken');
  return response;
}

export const config = {
  /**
   * 정적 자산(`_next/static`, `_next/image`, `favicon.ico`, `icons`, 확장자가 있는 파일)과
   * Next.js 내부 라우터 프리페치 요청을 제외한 모든 경로에 프록시를 적용합니다.
   * 브라우저 주소창 프리렌더링(`Purpose: prefetch`)은 실제 첫 화면이 되므로 제외하지 않습니다.
   */
  matcher: [
    {
      source: '/((?!_next/static|_next/image|favicon.ico|icons|.*\\..*).*)',
      missing: [{ type: 'header', key: 'next-router-prefetch' }],
    },
  ],
};
