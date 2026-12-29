'use client';

import { CheckCircle2 } from 'lucide-react';
import { useEffect, useRef, useState } from 'react';
import { GLOBAL_TOAST_EVENT, ToastPayload } from '@/shared/lib/toast';

const TOAST_DURATION_MS = 2600;

/**
 * 루트 레이아웃에 한 번 마운트되어 전역 상태 알림(로그아웃 완료 등)을 하단 중앙에 표시합니다.
 */
export default function GlobalToast() {
  const [message, setMessage] = useState<string | null>(null);
  const timerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(() => {
    const handleToast = (event: Event) => {
      const detail = (event as CustomEvent<ToastPayload>).detail;
      if (!detail?.message) return;

      setMessage(detail.message);
      if (timerRef.current) {
        clearTimeout(timerRef.current);
      }
      timerRef.current = setTimeout(() => {
        setMessage(null);
        timerRef.current = null;
      }, TOAST_DURATION_MS);
    };

    window.addEventListener(GLOBAL_TOAST_EVENT, handleToast);
    return () => {
      window.removeEventListener(GLOBAL_TOAST_EVENT, handleToast);
      if (timerRef.current) {
        clearTimeout(timerRef.current);
      }
    };
  }, []);

  if (!message) return null;

  return (
    <div
      role="status"
      aria-live="polite"
      className="pointer-events-none fixed inset-x-0 bottom-6 z-50 flex justify-center px-4"
    >
      <div className="flex items-center gap-2 rounded-full bg-gray-900/95 px-4 py-2.5 text-sm font-medium text-white shadow-lg backdrop-blur-sm duration-150 animate-in fade-in-0 slide-in-from-bottom-2">
        <CheckCircle2 className="h-4 w-4 shrink-0 text-emerald-400" aria-hidden="true" />
        <span>{message}</span>
      </div>
    </div>
  );
}
