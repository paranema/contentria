import { apiGet, apiPatch, apiPost } from '@/shared/api/client';
import { CodeSentResponse, MobileSession, MyProfile, PublicProfile } from '../types';

export function mobileLogin(email: string, password: string): Promise<MobileSession> {
  return apiPost<MobileSession>(
    '/api/auth/mobile/login',
    { email, password },
    { skipAuth: true }
  );
}

export function mobileStartSignUp(email: string): Promise<CodeSentResponse> {
  return apiPost<CodeSentResponse>(
    '/api/auth/mobile/sign-up/start',
    { email },
    { skipAuth: true }
  );
}

export function mobileCompleteSignUp(
  attemptId: string,
  code: string,
  password: string
): Promise<MobileSession> {
  return apiPost<MobileSession>(
    '/api/auth/mobile/sign-up/complete',
    { attemptId, code, password },
    { skipAuth: true }
  );
}

export function mobileLogout(refreshToken?: string | null): Promise<void> {
  return apiPost<void>(
    '/api/auth/mobile/logout',
    refreshToken ? { refreshToken } : {},
    { skipAuth: true }
  );
}

export function mobileExchangeSocialCode(code: string): Promise<MobileSession> {
  return apiPost<MobileSession>(
    '/api/auth/mobile/social/exchange',
    { code },
    { skipAuth: true }
  );
}

export function fetchMyProfile(): Promise<MyProfile> {
  return apiGet<MyProfile>('/api/me/profile');
}

export function renameMyProfile(displayName: string): Promise<MyProfile> {
  return apiPatch<MyProfile>('/api/me/profile', { displayName });
}

export function fetchPublicProfiles(ids: string[]): Promise<PublicProfile[]> {
  if (ids.length === 0) return Promise.resolve([]);
  const unique = Array.from(new Set(ids)).slice(0, 100);
  const query = new URLSearchParams({ ids: unique.join(',') });
  return apiGet<PublicProfile[]>(`/api/members/profiles?${query.toString()}`);
}
