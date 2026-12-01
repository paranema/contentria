'use client';

import { useCallback, useEffect, useState } from 'react';

export const DEFAULT_RESEND_COOLDOWN_SECONDS = 60;

/**
 * 인증 코드 재발송 버튼의 남은 대기 시간(초)을 관리하는 훅입니다.
 * 백그라운드 탭 스로틀링이 발생하더라도 목표 시각(`unlockAtMs`)과 현재 시각의 차이로 정확한 잔여 초를 계산합니다.
 */
export function useResendCooldown() {
  const [unlockAtMs, setUnlockAtMs] = useState<number | null>(null);
  const [remainingSeconds, setRemainingSeconds] = useState(0);

  const startCooldown = useCallback((seconds: number = DEFAULT_RESEND_COOLDOWN_SECONDS) => {
    const safeSeconds = Math.max(0, Math.ceil(seconds));
    if (safeSeconds === 0) {
      setUnlockAtMs(null);
      setRemainingSeconds(0);
      return;
    }
    setUnlockAtMs(Date.now() + safeSeconds * 1000);
    setRemainingSeconds(safeSeconds);
  }, []);

  const clearCooldown = useCallback(() => {
    setUnlockAtMs(null);
    setRemainingSeconds(0);
  }, []);

  useEffect(() => {
    if (unlockAtMs === null) return;

    const tick = () => {
      const diffMs = unlockAtMs - Date.now();
      if (diffMs <= 0) {
        setUnlockAtMs(null);
        setRemainingSeconds(0);
        return;
      }
      setRemainingSeconds(Math.ceil(diffMs / 1000));
    };

    tick();
    const timer = window.setInterval(tick, 1000);
    return () => window.clearInterval(timer);
  }, [unlockAtMs]);

  return { remainingSeconds, startCooldown, clearCooldown };
}
