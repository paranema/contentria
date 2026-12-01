import { SerializedError } from '@/shared/api/actionResult';

/** 단순 메시지 표시 외에 화면 흐름 분기에 사용되는 회원 API 에러 코드입니다. */
export const MEMBER_ERRORS = {
  RECAPTCHA_CHALLENGE_REQUIRED: 'RECAPTCHA_CHALLENGE_REQUIRED',
  VERIFICATION_MISMATCH: 'VERIFICATION_MISMATCH',
  VERIFICATION_LOCKED: 'VERIFICATION_LOCKED',
  VERIFICATION_EXPIRED: 'VERIFICATION_EXPIRED',
  TOO_MANY_REQUESTS: 'TOO_MANY_REQUESTS',
} as const;

/** 인증 코드 입력 시도가 잠기거나 만료되어 처음부터 다시 시작해야 하는지 판별합니다. */
export function isAttemptOver(error: Pick<SerializedError, 'code'>): boolean {
  return (
    error.code === MEMBER_ERRORS.VERIFICATION_LOCKED ||
    error.code === MEMBER_ERRORS.VERIFICATION_EXPIRED
  );
}

const MESSAGES: Record<string, string> = {
  INVALID_CREDENTIALS: '이메일 또는 비밀번호가 일치하지 않습니다.',
  ACCOUNT_NOT_ACTIVE: '로그인할 수 없는 계정입니다.',
  INVALID_EMAIL: '사용할 수 있는 이메일 주소를 입력해 주세요.',
  INVALID_REQUEST: '입력한 내용을 확인해 주세요.',
  VERIFICATION_MISMATCH: '인증 코드가 일치하지 않습니다. 확인 후 다시 입력해 주세요.',
  VERIFICATION_LOCKED: '인증 코드를 여러 번 잘못 입력했습니다. 처음부터 다시 시도해 주세요.',
  VERIFICATION_EXPIRED: '인증 코드의 유효 시간이 만료되었습니다. 처음부터 다시 시도해 주세요.',
  RECAPTCHA_CHALLENGE_REQUIRED: '로봇이 아님을 확인해 주세요.',
  RECAPTCHA_FAILED: '보안 확인에 실패했습니다. 다시 시도해 주세요.',
  RECAPTCHA_UNAVAILABLE: '보안 확인 서버와 통신할 수 없습니다. 잠시 후 다시 시도해 주세요.',
  DISPLAY_NAME_TAKEN: '다른 회원이 이미 사용 중인 이름입니다.',
  INVALID_PROFILE: '사용할 수 없는 이름입니다.',
  CURRENT_PASSWORD_MISMATCH: '현재 비밀번호가 일치하지 않습니다.',
  PASSWORD_NOT_SET: '비밀번호가 설정되지 않은 계정입니다. 설정 링크를 받아 주세요.',
  PASSWORD_ALREADY_SET: '이미 비밀번호가 설정된 계정입니다.',
  EMAIL_IN_USE: '다른 계정에서 사용 중인 이메일 주소입니다.',
  EMAIL_UNCHANGED: '현재 사용 중인 이메일 주소와 같습니다.',
  LAST_CREDENTIAL: '남은 로그인 수단이 없어 연동을 해제할 수 없습니다.',
  PROVIDER_NOT_LINKED: '연동되지 않은 소셜 계정입니다.',
  SOCIAL_IDENTITY_TAKEN: '해당 Google 계정은 이미 다른 회원과 연동되어 있습니다.',
  PROVIDER_ALREADY_LINKED: '이미 다른 Google 계정이 연동되어 있습니다.',
  SIGN_IN_REQUIRED: '로그인한 뒤 다시 시도해 주세요.',
  INVALID_PASSWORD_TOKEN: '유효하지 않거나 만료된 링크입니다. 새 링크를 요청해 주세요.',
  // 소셜 로그인 실패는 로그인 페이지의 ?error=<code> 쿼리로 전달됩니다.
  SOCIAL_EMAIL_MISSING:
    'Google에서 이메일 주소를 제공하지 않았습니다. 이메일 제공을 허용한 뒤 다시 시도해 주세요.',
  SOCIAL_EMAIL_NOT_VERIFIED: 'Google 계정의 이메일 주소가 인증되지 않았습니다.',
  SOCIAL_LOGIN_FAILED: 'Google 로그인에 실패했습니다. 다시 시도해 주세요.',
};

const PROVIDER_NAMES: Record<string, string> = {
  EMAIL: '이메일과 비밀번호',
  GOOGLE: 'Google',
};

const DEFAULT_MESSAGE = '문제가 발생했습니다. 다시 시도해 주세요.';

/** 실패한 회원 요청에 대해 사용자에게 표시할 한국어 안내 문구를 반환합니다. */
export function memberErrorMessage(
  error: Pick<SerializedError, 'code' | 'providers' | 'retryAfterSeconds'> | null | undefined
): string | null {
  if (!error) return null;
  if (error.code === 'EMAIL_ALREADY_REGISTERED') {
    const ways = (error.providers ?? []).map((provider) => PROVIDER_NAMES[provider] ?? provider);
    return ways.length > 0
      ? `이미 가입된 이메일입니다. ${ways.join(' 또는 ')}로 로그인해 주세요.`
      : '이미 가입된 이메일입니다. 로그인해 주세요.';
  }
  if (error.code === MEMBER_ERRORS.TOO_MANY_REQUESTS) {
    const wait = error.retryAfterSeconds;
    if (wait && wait >= 60) {
      return `요청이 너무 많습니다. 약 ${Math.ceil(wait / 60)}분 후에 다시 시도해 주세요.`;
    }
    if (wait && wait > 0) {
      return `잠시 후(${wait}초 뒤) 다시 요청해 주세요.`;
    }
    return '요청이 너무 많습니다. 잠시 후 다시 시도해 주세요.';
  }
  return MESSAGES[error.code] ?? DEFAULT_MESSAGE;
}

/** 계정 설정 화면에서 발생한 요청 실패에 대한 한국어 안내 문구를 반환합니다. */
export function accountErrorMessage(
  error: Pick<SerializedError, 'code' | 'providers' | 'retryAfterSeconds'>
): string {
  if (error.code === 'SOCIAL_LOGIN_FAILED') {
    return 'Google 연동에 실패했습니다. 다시 시도해 주세요.';
  }
  return memberErrorMessage(error) ?? DEFAULT_MESSAGE;
}
