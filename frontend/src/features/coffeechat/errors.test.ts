import { describe, expect, it } from 'vitest';
import { ApiError } from '@/shared/api/apiError';
import { coffeeChatErrorMessage } from './errors';

describe('coffeeChatErrorMessage', () => {
  it('maps known coffee chat error codes to Korean messages', () => {
    expect(coffeeChatErrorMessage({ code: 'SUBSCRIPTION_REQUIRED' })).toBe(
      '이 블로그는 구독자만 커피챗을 신청할 수 있습니다.'
    );
    expect(coffeeChatErrorMessage({ code: 'DUPLICATE_OPEN_SESSION' })).toBe(
      '이미 이 블로그와 대기 중이거나 진행 중인 커피챗이 있습니다.'
    );
    expect(coffeeChatErrorMessage({ code: 'COFFEE_CHAT_DISABLED' })).toBe(
      '현재 이 블로그는 커피챗 신청을 받고 있지 않습니다.'
    );
  });

  it('preserves existingSessionId on ApiError for duplicate open session responses', () => {
    const err = ApiError.from(409, {
      code: 'DUPLICATE_OPEN_SESSION',
      message: 'An open coffee chat session already exists with this blog.',
      existingSessionId: '01938a00-0000-7000-8000-000000000001',
    });

    expect(err.code).toBe('DUPLICATE_OPEN_SESSION');
    expect(err.existingSessionId).toBe('01938a00-0000-7000-8000-000000000001');
  });
});
