const DEFAULT_BASE_URL = 'https://www.contentria.com';

function stripTrailingSlash(url: string): string {
  return url.replace(/\/+$/, '');
}

/** 백엔드 REST API 기본 주소입니다. 로컬 테스트 시 EXPO_PUBLIC_API_BASE_URL로 재정의합니다. */
export const API_BASE_URL = stripTrailingSlash(
  process.env.EXPO_PUBLIC_API_BASE_URL || DEFAULT_BASE_URL
);

/** 웹뷰(게시글 본문 등)에서 불러올 웹 프론트엔드 기본 주소입니다. */
export const WEB_BASE_URL = stripTrailingSlash(
  process.env.EXPO_PUBLIC_WEB_BASE_URL || API_BASE_URL
);
