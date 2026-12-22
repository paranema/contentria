import { afterEach, describe, expect, it, vi } from 'vitest';
import { NextRequest } from 'next/server';
import proxy, { mergeRequestCookies } from './proxy';

function mockRefreshSuccess(accessToken: string, refreshToken: string) {
  const headers = new Headers();
  headers.append(
    'set-cookie',
    `accessToken=${accessToken}; Path=/; Max-Age=900; HttpOnly; Secure; SameSite=Lax`
  );
  headers.append(
    'set-cookie',
    `refreshToken=${refreshToken}; Path=/; Max-Age=604800; HttpOnly; Secure; SameSite=Lax`
  );
  return vi
    .spyOn(globalThis, 'fetch')
    .mockResolvedValueOnce(new Response(null, { status: 200, headers }));
}

describe('mergeRequestCookies', () => {
  it('기존 쿠키와 요청 헤더를 유지하면서 갱신된 세션 쿠키만 교체한다', () => {
    const originalHeaders = new Headers({
      'user-agent': 'test-agent',
      cookie: 'activeBlogSlug=shlee; refreshToken=old-refresh',
    });

    const merged = mergeRequestCookies(
      [
        { name: 'activeBlogSlug', value: 'shlee' },
        { name: 'refreshToken', value: 'old-refresh' },
      ],
      [
        { name: 'accessToken', value: 'new-access', httpOnly: true, secure: true },
        { name: 'refreshToken', value: 'new-refresh', httpOnly: true, secure: true },
      ],
      originalHeaders
    );

    expect(merged.get('user-agent')).toBe('test-agent');
    const cookieHeader = merged.get('cookie') ?? '';
    expect(cookieHeader).toContain('activeBlogSlug=shlee');
    expect(cookieHeader).toContain('accessToken=new-access');
    expect(cookieHeader).toContain('refreshToken=new-refresh');
    expect(cookieHeader).not.toContain('old-refresh');
  });
});

describe('proxy', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('accessToken 만료 후 갱신에 성공하면 307 리다이렉트 없이 요청 쿠키와 응답 쿠키를 함께 갱신한다', async () => {
    mockRefreshSuccess('fresh-access-1', 'fresh-refresh-1');

    const request = new NextRequest('https://www.contentria.com/dashboard', {
      headers: {
        cookie: 'refreshToken=stale-refresh-1; activeBlogSlug=shlee',
      },
    });

    const response = await proxy(request);

    expect(response.status).toBe(200);
    expect(response.headers.get('location')).toBeNull();
    expect(response.cookies.get('accessToken')?.value).toBe('fresh-access-1');
    expect(response.cookies.get('refreshToken')?.value).toBe('fresh-refresh-1');

    const forwardedCookie = response.headers.get('x-middleware-request-cookie') ?? '';
    expect(forwardedCookie).toContain('accessToken=fresh-access-1');
    expect(forwardedCookie).toContain('refreshToken=fresh-refresh-1');
    expect(forwardedCookie).toContain('activeBlogSlug=shlee');
  });

  it('보호 페이지에서 토큰 갱신에 실패하면 로그인 페이지로 리다이렉트하고 쿠키를 정리한다', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(new Response(null, { status: 401 }));

    const request = new NextRequest('https://www.contentria.com/dashboard', {
      headers: {
        cookie: 'refreshToken=invalid-refresh-2',
      },
    });

    const response = await proxy(request);

    expect(response.status).toBe(307);
    expect(response.headers.get('location')).toBe(
      'https://www.contentria.com/login?redirect=%2Fdashboard'
    );
  });

  it('공개 페이지에서 토큰 갱신에 실패하면 리다이렉트 없이 통과하고 세션 쿠키만 정리한다', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(new Response(null, { status: 401 }));

    const request = new NextRequest('https://www.contentria.com/', {
      headers: {
        cookie: 'refreshToken=invalid-refresh-3',
      },
    });

    const response = await proxy(request);

    expect(response.status).toBe(200);
    expect(response.headers.get('location')).toBeNull();
  });
});
