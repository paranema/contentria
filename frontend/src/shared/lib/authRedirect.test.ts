import { describe, expect, it } from 'vitest';
import { sanitizeInternalRedirect, withRedirectQuery } from './authRedirect';

describe('authRedirect', () => {
  it('사이트 내부 공개·대시보드 경로는 그대로 허용한다', () => {
    expect(sanitizeInternalRedirect('/@devlog/hello-world')).toBe('/@devlog/hello-world');
    expect(sanitizeInternalRedirect('/dashboard/posts?page=2')).toBe('/dashboard/posts?page=2');
  });

  it('외부 URL, 프로토콜 상대 경로, 인증 경로 자체는 거부한다', () => {
    expect(sanitizeInternalRedirect('https://evil.example.com')).toBeNull();
    expect(sanitizeInternalRedirect('//evil.example.com')).toBeNull();
    expect(sanitizeInternalRedirect('/login')).toBeNull();
    expect(sanitizeInternalRedirect('/signup?redirect=/')).toBeNull();
    expect(sanitizeInternalRedirect('/password/reset')).toBeNull();
    expect(sanitizeInternalRedirect('')).toBeNull();
  });

  it('withRedirectQuery는 유효한 경로만 인코딩해 붙인다', () => {
    expect(withRedirectQuery('/signup', '/@devlog/post-1')).toBe(
      '/signup?redirect=%2F%40devlog%2Fpost-1'
    );
    expect(withRedirectQuery('/signup', '//evil.example.com')).toBe('/signup');
  });
});
