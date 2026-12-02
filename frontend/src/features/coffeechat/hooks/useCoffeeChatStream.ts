'use client';

import { useEffect, useRef } from 'react';
import { CoffeeChatMessage } from '../types';

export interface SessionUpdatedPayload {
  sessionId: string;
  status: string;
}

export interface SessionReadPayload {
  sessionId: string;
  readerId: string;
  readAt: string;
}

interface UseCoffeeChatStreamHandlers {
  enabled?: boolean;
  onMessageCreated?: (message: CoffeeChatMessage) => void;
  onSessionUpdated?: (payload: SessionUpdatedPayload) => void;
  onSessionRead?: (payload: SessionReadPayload) => void;
}

/**
 * 사용자 단위 단일 SSE 스트림(`/api/me/coffee-chats/stream`)을 구독해
 * 새 메시지, 세션 상태 변경, 읽음 이벤트를 실시간으로 전달합니다.
 */
export function useCoffeeChatStream({
  enabled = true,
  onMessageCreated,
  onSessionUpdated,
  onSessionRead,
}: UseCoffeeChatStreamHandlers) {
  const handlersRef = useRef({ onMessageCreated, onSessionUpdated, onSessionRead });

  useEffect(() => {
    handlersRef.current = { onMessageCreated, onSessionUpdated, onSessionRead };
  }, [onMessageCreated, onSessionUpdated, onSessionRead]);

  useEffect(() => {
    if (!enabled || typeof window === 'undefined' || typeof EventSource === 'undefined') {
      return;
    }

    const source = new EventSource('/api/me/coffee-chats/stream', { withCredentials: true });

    const handleMessageCreated = (event: MessageEvent<string>) => {
      try {
        const parsed = JSON.parse(event.data) as CoffeeChatMessage;
        handlersRef.current.onMessageCreated?.(parsed);
      } catch {
        // 잘못된 페이로드는 무시합니다.
      }
    };

    const handleSessionUpdated = (event: MessageEvent<string>) => {
      try {
        const parsed = JSON.parse(event.data) as SessionUpdatedPayload;
        handlersRef.current.onSessionUpdated?.(parsed);
      } catch {
        // 잘못된 페이로드는 무시합니다.
      }
    };

    const handleSessionRead = (event: MessageEvent<string>) => {
      try {
        const parsed = JSON.parse(event.data) as SessionReadPayload;
        handlersRef.current.onSessionRead?.(parsed);
      } catch {
        // 잘못된 페이로드는 무시합니다.
      }
    };

    source.addEventListener('message.created', handleMessageCreated as EventListener);
    source.addEventListener('session.updated', handleSessionUpdated as EventListener);
    source.addEventListener('session.read', handleSessionRead as EventListener);

    return () => {
      source.removeEventListener('message.created', handleMessageCreated as EventListener);
      source.removeEventListener('session.updated', handleSessionUpdated as EventListener);
      source.removeEventListener('session.read', handleSessionRead as EventListener);
      source.close();
    };
  }, [enabled]);
}
