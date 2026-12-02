import { cookies } from 'next/headers';
import { NextRequest } from 'next/server';
import { getApiBaseUrl } from '@/shared/api/apiBase';

export const dynamic = 'force-dynamic';
export const runtime = 'nodejs';

/**
 * 로컬 개발 환경(`localhost:3000`)에서 브라우저 `EventSource('/api/me/coffee-chats/stream')` 요청을
 * 백엔드 SSE 엔드포인트로 중계합니다. 운영·개발 클러스터에서는 Envoy Gateway가 `/api` 경로를 백엔드로 직접 라우팅합니다.
 */
export async function GET(request: NextRequest) {
  const store = await cookies();
  const accessToken = store.get('accessToken')?.value;
  if (!accessToken) {
    return new Response(JSON.stringify({ code: 'UNAUTHORIZED', message: 'Login required.' }), {
      status: 401,
      headers: { 'Content-Type': 'application/json' },
    });
  }

  const upstream = await fetch(`${getApiBaseUrl()}/api/me/coffee-chats/stream`, {
    method: 'GET',
    headers: {
      Accept: 'text/event-stream',
      Authorization: `Bearer ${accessToken}`,
      ...(request.headers.get('Last-Event-ID')
        ? { 'Last-Event-ID': request.headers.get('Last-Event-ID')! }
        : {}),
    },
    signal: request.signal,
    cache: 'no-store',
  });

  if (!upstream.ok || !upstream.body) {
    return new Response(null, { status: upstream.status });
  }

  return new Response(upstream.body, {
    status: 200,
    headers: {
      'Content-Type': 'text/event-stream; charset=utf-8',
      'Cache-Control': 'no-cache, no-transform',
      Connection: 'keep-alive',
      'X-Accel-Buffering': 'no',
    },
  });
}
