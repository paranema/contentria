import LoginContainer from '@/features/member/components/login/LoginContainer';
import { memberErrorMessage } from '@/features/member/errors';
import { sanitizeInternalRedirect } from '@/shared/lib/authRedirect';

/**
 * 쿼리 파라미터에 따른 안내 메시지와 복귀 경로를 전달합니다.
 * - `?error=<code>`: Google 로그인 실패 시 API 서버가 리다이렉트하며 전달한 오류 코드입니다.
 * - `?alert=session_expired`: proxy.ts 또는 apiServer에서 세션 만료를 감지한 경우입니다.
 * - `?redirect=<path>`: 구독·댓글 등 이전 화면에서 진입했을 때 유지할 복귀 경로입니다.
 */
export default async function LoginPage({
  searchParams,
}: {
  searchParams: Promise<{ error?: string; alert?: string; redirect?: string }>;
}) {
  const { error, alert, redirect } = await searchParams;
  const notice = error
    ? memberErrorMessage({ code: error })
    : alert === 'session_expired'
      ? '세션이 만료되었습니다. 다시 로그인해 주세요.'
      : null;
  return <LoginContainer notice={notice} redirectTo={sanitizeInternalRedirect(redirect)} />;
}
