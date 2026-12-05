import { API_BASE_URL } from '@/shared/config/env';
import { clearTokens, getTokens, saveTokens, StoredTokens } from './tokenStore';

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

interface RefreshResponse extends StoredTokens {
  accountId: string;
}

type SessionExpiredListener = () => void;
const sessionExpiredListeners = new Set<SessionExpiredListener>();

export function onSessionExpired(listener: SessionExpiredListener): () => void {
  sessionExpiredListeners.add(listener);
  return () => {
    sessionExpiredListeners.delete(listener);
  };
}

function notifySessionExpired() {
  for (const listener of sessionExpiredListeners) {
    listener();
  }
}

let inFlightRefresh: Promise<StoredTokens | null> | null = null;

async function refreshSessionTokens(): Promise<StoredTokens | null> {
  if (inFlightRefresh) {
    return inFlightRefresh;
  }

  inFlightRefresh = (async () => {
    const current = await getTokens();
    if (!current?.refreshToken) {
      return null;
    }

    try {
      const response = await fetch(`${API_BASE_URL}/api/auth/mobile/refresh`, {
        method: 'POST',
        headers: {
          Accept: 'application/json',
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ refreshToken: current.refreshToken }),
      });

      if (!response.ok) {
        await clearTokens();
        notifySessionExpired();
        return null;
      }

      const data = (await response.json()) as RefreshResponse;
      const next: StoredTokens = {
        accessToken: data.accessToken,
        refreshToken: data.refreshToken,
        accessTokenExpiresAt: data.accessTokenExpiresAt,
        refreshTokenExpiresAt: data.refreshTokenExpiresAt,
      };
      await saveTokens(next);
      return next;
    } catch {
      return null;
    } finally {
      inFlightRefresh = null;
    }
  })();

  return inFlightRefresh;
}

interface RequestOptions {
  method: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
  body?: unknown;
  signal?: AbortSignal;
  skipAuth?: boolean;
}

async function performFetch(
  path: string,
  options: RequestOptions,
  accessToken?: string
): Promise<Response> {
  const headers: Record<string, string> = {
    Accept: 'application/json',
  };
  if (options.body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  if (accessToken) {
    headers.Authorization = `Bearer ${accessToken}`;
  }

  return fetch(`${API_BASE_URL}${path}`, {
    method: options.method,
    headers,
    body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
    signal: options.signal,
  });
}

async function parseError(response: Response): Promise<ApiError> {
  const body = (await response.json().catch(() => ({}))) as ErrorBody;
  return new ApiError(
    response.status,
    body.code ?? 'HTTP_ERROR',
    body.message ?? `요청에 실패했습니다 (${response.status}).`
  );
}

/**
 * Contentria REST API 요청을 수행합니다.
 * 저장된 Bearer 토큰을 자동으로 첨부하며, 401 응답 시 리프레시 토큰으로 1회 자동 갱신 후 재시도합니다.
 */
export async function apiRequest<T>(path: string, options: RequestOptions): Promise<T> {
  const tokens = options.skipAuth ? null : await getTokens();
  let response = await performFetch(path, options, tokens?.accessToken);

  if (response.status === 401 && !options.skipAuth && tokens?.refreshToken) {
    const refreshed = await refreshSessionTokens();
    if (refreshed) {
      response = await performFetch(path, options, refreshed.accessToken);
    }
  }

  if (!response.ok) {
    throw await parseError(response);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  const text = await response.text();
  if (!text) {
    return undefined as T;
  }
  return JSON.parse(text) as T;
}

export function apiGet<T>(path: string, signal?: AbortSignal): Promise<T> {
  return apiRequest<T>(path, { method: 'GET', signal });
}

export function apiPost<T>(
  path: string,
  body?: unknown,
  options?: { skipAuth?: boolean; signal?: AbortSignal }
): Promise<T> {
  return apiRequest<T>(path, {
    method: 'POST',
    body,
    skipAuth: options?.skipAuth,
    signal: options?.signal,
  });
}

export function apiPut<T = void>(path: string, body?: unknown): Promise<T> {
  return apiRequest<T>(path, { method: 'PUT', body });
}

export function apiPatch<T>(path: string, body?: unknown): Promise<T> {
  return apiRequest<T>(path, { method: 'PATCH', body });
}

export function apiDelete<T = void>(path: string): Promise<T> {
  return apiRequest<T>(path, { method: 'DELETE' });
}
