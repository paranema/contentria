import { describe, expect, it } from 'vitest';
import { isAttemptOver, accountErrorMessage, memberErrorMessage } from './errors';

describe('memberErrorMessage', () => {
  it('이미 가입된 이메일의 로그인 수단을 한국어로 안내한다', () => {
    expect(
      memberErrorMessage({ code: 'EMAIL_ALREADY_REGISTERED', providers: ['EMAIL', 'GOOGLE'] })
    ).toBe('이미 가입된 이메일입니다. 이메일과 비밀번호 또는 Google로 로그인해 주세요.');
    expect(memberErrorMessage({ code: 'EMAIL_ALREADY_REGISTERED' })).toBe(
      '이미 가입된 이메일입니다. 로그인해 주세요.'
    );
  });

  it('API 오류 코드별 안내 문구와 기본 대체 문구를 반환한다', () => {
    expect(memberErrorMessage({ code: 'INVALID_CREDENTIALS' })).toBe(
      '이메일 또는 비밀번호가 일치하지 않습니다.'
    );
    expect(memberErrorMessage({ code: 'SOCIAL_EMAIL_MISSING' })).toContain('Google');
    expect(memberErrorMessage({ code: 'SOMETHING_NEW' })).toBe(
      '문제가 발생했습니다. 다시 시도해 주세요.'
    );
    expect(memberErrorMessage(null)).toBeNull();
  });

  it('속도 제한(TOO_MANY_REQUESTS) 시 남은 대기 초에 맞춰 한국어로 안내한다', () => {
    expect(memberErrorMessage({ code: 'TOO_MANY_REQUESTS', retryAfterSeconds: 45 })).toBe(
      '잠시 후(45초 뒤) 다시 요청해 주세요.'
    );
    expect(memberErrorMessage({ code: 'TOO_MANY_REQUESTS', retryAfterSeconds: 125 })).toBe(
      '요청이 너무 많습니다. 약 3분 후에 다시 시도해 주세요.'
    );
    expect(memberErrorMessage({ code: 'TOO_MANY_REQUESTS' })).toBe(
      '요청이 너무 많습니다. 잠시 후 다시 시도해 주세요.'
    );
  });
});

describe('isAttemptOver', () => {
  it('코드가 잠기거나 만료된 경우에만 시도가 종료된 것으로 판단한다', () => {
    expect(isAttemptOver({ code: 'VERIFICATION_LOCKED' })).toBe(true);
    expect(isAttemptOver({ code: 'VERIFICATION_EXPIRED' })).toBe(true);
    expect(isAttemptOver({ code: 'VERIFICATION_MISMATCH' })).toBe(false);
  });
});

describe('accountErrorMessage', () => {
  it('설정 화면 문맥에 맞는 한국어 오류 문구를 반환한다', () => {
    expect(accountErrorMessage({ code: 'VERIFICATION_MISMATCH' })).toBe(
      '인증 코드가 일치하지 않습니다. 확인 후 다시 입력해 주세요.'
    );
    expect(accountErrorMessage({ code: 'SOCIAL_LOGIN_FAILED' })).toBe(
      'Google 연동에 실패했습니다. 다시 시도해 주세요.'
    );
    expect(accountErrorMessage({ code: 'SOCIAL_IDENTITY_TAKEN' })).toBe(
      '해당 Google 계정은 이미 다른 회원과 연동되어 있습니다.'
    );
    expect(accountErrorMessage({ code: 'TOO_MANY_REQUESTS', retryAfterSeconds: 30 })).toBe(
      '잠시 후(30초 뒤) 다시 요청해 주세요.'
    );
    expect(accountErrorMessage({ code: 'SOMETHING_NEW' })).toBe(
      '문제가 발생했습니다. 다시 시도해 주세요.'
    );
  });
});
