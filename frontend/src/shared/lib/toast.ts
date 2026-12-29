export const GLOBAL_TOAST_EVENT = 'contentria:toast';

export interface ToastPayload {
  message: string;
}

/**
 * 루트 레이아웃의 `GlobalToast`에 짧은 상태 알림 메시지를 표시합니다.
 * 컴포넌트 언마운트(로그아웃 등)나 라우트 전환 직후에도 메시지가 유지됩니다.
 */
export function showToast(message: string): void {
  if (typeof window === 'undefined') return;
  window.dispatchEvent(
    new CustomEvent<ToastPayload>(GLOBAL_TOAST_EVENT, {
      detail: { message },
    })
  );
}
