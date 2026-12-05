import { API_BASE_URL } from '@/shared/config/env';

export class ApiError extends Error {
  constructor(
    public readonly status: number,
    public readonly code: string,
    message: string
  ) {
    super(message);
    this.name = 'ApiError';
  }
}

interface ErrorBody {
  code?: string;
  message?: string;
}

/**
 * Contentria REST API GET 요청을 수행합니다.
 * 추후 Bearer 토큰 인증이 도입되면 이 계층에서 Authorization 헤더를 일괄 주입합니다.
 */
export async function apiGet<T>(path: string, signal?: AbortSignal): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method: 'GET',
    headers: {
      Accept: 'application/json',
    },
    signal,
  });

  if (!response.ok) {
    const body = (await response.json().catch(() => ({}))) as ErrorBody;
    throw new ApiError(
      response.status,
      body.code ?? 'HTTP_ERROR',
      body.message ?? `요청에 실패했습니다 (${response.status}).`
    );
  }

  return (await response.json()) as T;
}
