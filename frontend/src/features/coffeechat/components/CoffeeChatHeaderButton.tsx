'use client';

import { useCallback, useEffect, useMemo, useRef, useState, useTransition } from 'react';
import Image from 'next/image';
import Link from 'next/link';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft, ArrowRight, ArrowUpRight, Check, Coffee, Loader2, Send, X } from 'lucide-react';
import { PATHS } from '@/shared/constants/paths';
import { formatPostDate } from '@/shared/lib/dateFormatUtil';
import { getHighResGoogleProfileImage } from '@/shared/lib/imageUtil';
import { Button } from '@/shared/ui/button';
import {
  acceptCoffeeChatAction,
  cancelCoffeeChatAction,
  declineCoffeeChatAction,
  getCoffeeChatMessages,
  getMyCoffeeChatDetail,
  getMyCoffeeChats,
  markCoffeeChatReadAction,
  sendCoffeeChatMessageAction,
} from '../api/coffeeChat';
import { coffeeChatErrorMessage } from '../errors';
import { coffeeChatKeys } from '../hooks/keys';
import { useCoffeeChatStream } from '../hooks/useCoffeeChatStream';
import { useCoffeeChatUnreadCount } from '../hooks/useCoffeeChatUnread';
import { CoffeeChatListFilter, CoffeeChatMessage, CoffeeChatSessionItem } from '../types';
import { findLastReadOwnMessageId, formatMessageTime, statusBadgeMeta } from '../utils/chatDisplay';

interface CoffeeChatHeaderButtonProps {
  currentAccountId?: string;
}

const QUICK_FILTERS: { value: CoffeeChatListFilter; label: string }[] = [
  { value: 'ALL', label: '전체' },
  { value: 'ACTIVE', label: '대화 중' },
  { value: 'PENDING', label: '대기' },
];

/**
 * 상단 헤더에 배치되는 커피챗 아이콘 버튼 및 전환형 미니 채팅 팝오버입니다.
 * 읽고 있던 게시글 페이지를 벗어나지 않고 목록 확인, 수락·거절, 실시간 메시지 답장을 바로 처리할 수 있습니다.
 */
export default function CoffeeChatHeaderButton({ currentAccountId }: CoffeeChatHeaderButtonProps) {
  const queryClient = useQueryClient();
  const containerRef = useRef<HTMLDivElement>(null);
  const bottomRef = useRef<HTMLDivElement>(null);

  const [isOpen, setIsOpen] = useState(false);
  const [filter, setFilter] = useState<CoffeeChatListFilter>('ALL');
  const [selectedSession, setSelectedSession] = useState<CoffeeChatSessionItem | null>(null);
  const [messages, setMessages] = useState<CoffeeChatMessage[]>([]);
  const [isLoadingRoom, setIsLoadingRoom] = useState(false);
  const [draft, setDraft] = useState('');
  const [isSending, setIsSending] = useState(false);
  const [isPending, startTransition] = useTransition();

  const selectedIdRef = useRef<string | null>(null);
  useEffect(() => {
    selectedIdRef.current = selectedSession?.sessionId ?? null;
  }, [selectedSession]);

  const { data: unread = 0, refetch: refetchUnread } = useCoffeeChatUnreadCount(true);

  const {
    data: sessionPage,
    isPending: isListPending,
    refetch: refetchList,
  } = useQuery({
    queryKey: coffeeChatKeys.list(filter),
    queryFn: () => getMyCoffeeChats(filter),
    enabled: isOpen,
    staleTime: 15_000,
    refetchOnWindowFocus: false,
  });

  const handlePrefetch = useCallback(() => {
    void queryClient.prefetchQuery({
      queryKey: coffeeChatKeys.list('ALL'),
      queryFn: () => getMyCoffeeChats('ALL'),
      staleTime: 15_000,
    });
  }, [queryClient]);

  const scrollToBottom = useCallback(() => {
    requestAnimationFrame(() => {
      bottomRef.current?.scrollIntoView({ behavior: 'smooth', block: 'end' });
    });
  }, []);

  const syncCaches = useCallback(() => {
    void queryClient.invalidateQueries({ queryKey: coffeeChatKeys.all });
  }, [queryClient]);

  useEffect(() => {
    if (!isOpen) return;

    const handleClickOutside = (event: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(event.target as Node)) {
        setIsOpen(false);
      }
    };
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setIsOpen(false);
      }
    };

    document.addEventListener('mousedown', handleClickOutside);
    document.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, [isOpen]);

  const openRoomInPopover = useCallback(
    async (item: CoffeeChatSessionItem) => {
      setSelectedSession({ ...item, unread: false });
      setIsLoadingRoom(true);
      try {
        const [detail, msgPage] = await Promise.all([
          getMyCoffeeChatDetail(item.sessionId),
          getCoffeeChatMessages(item.sessionId),
        ]);
        if (detail) {
          setSelectedSession({ ...detail, unread: false });
        }
        setMessages([...msgPage.messages].reverse());
        if (item.unread) {
          await markCoffeeChatReadAction(item.sessionId);
          syncCaches();
        }
        scrollToBottom();
      } finally {
        setIsLoadingRoom(false);
      }
    },
    [scrollToBottom, syncCaches]
  );

  useCoffeeChatStream({
    enabled: isOpen,
    onMessageCreated: (incoming) => {
      if (selectedIdRef.current === incoming.sessionId) {
        setMessages((prev) =>
          prev.some((m) => m.messageId === incoming.messageId) ? prev : [...prev, incoming]
        );
        scrollToBottom();
        if (currentAccountId && incoming.senderId !== currentAccountId) {
          void markCoffeeChatReadAction(incoming.sessionId).then(syncCaches);
        }
      } else {
        syncCaches();
      }
      void refetchList();
    },
    onSessionUpdated: ({ sessionId }) => {
      syncCaches();
      void refetchList();
      if (selectedIdRef.current === sessionId) {
        void Promise.all([getMyCoffeeChatDetail(sessionId), getCoffeeChatMessages(sessionId)]).then(
          ([detail, msgPage]) => {
            if (detail) setSelectedSession(detail);
            setMessages([...msgPage.messages].reverse());
            scrollToBottom();
          }
        );
      }
    },
    onSessionRead: ({ sessionId, readerId, readAt }) => {
      if (selectedIdRef.current === sessionId && readerId !== currentAccountId) {
        setSelectedSession((prev) => {
          if (!prev || prev.sessionId !== sessionId) return prev;
          return prev.hostId === readerId
            ? { ...prev, hostLastReadAt: readAt }
            : { ...prev, guestLastReadAt: readAt };
        });
      }
    },
  });

  const handleToggle = () => {
    const next = !isOpen;
    setIsOpen(next);
    if (next) {
      void refetchList();
      void refetchUnread();
    }
  };

  const handleSend = async () => {
    if (!selectedSession || selectedSession.status !== 'ACTIVE' || isSending) return;
    const trimmed = draft.trim();
    if (!trimmed) return;

    setIsSending(true);
    setDraft('');
    const result = await sendCoffeeChatMessageAction(selectedSession.sessionId, trimmed);
    setIsSending(false);

    if (!result.success) {
      setDraft(trimmed);
      alert(coffeeChatErrorMessage(result.error));
      return;
    }
    setMessages((prev) =>
      prev.some((m) => m.messageId === result.data.messageId) ? prev : [...prev, result.data]
    );
    scrollToBottom();
    void refetchList();
  };

  const handleAccept = () => {
    if (!selectedSession) return;
    startTransition(async () => {
      const result = await acceptCoffeeChatAction(selectedSession.sessionId);
      if (!result.success) {
        alert(coffeeChatErrorMessage(result.error));
        return;
      }
      await openRoomInPopover(selectedSession);
      syncCaches();
    });
  };

  const handleDecline = () => {
    if (!selectedSession) return;
    if (!confirm('이 커피챗 신청을 거절하시겠습니까?')) return;
    startTransition(async () => {
      const result = await declineCoffeeChatAction(selectedSession.sessionId);
      if (!result.success) {
        alert(coffeeChatErrorMessage(result.error));
        return;
      }
      await openRoomInPopover(selectedSession);
      syncCaches();
    });
  };

  const handleCancel = () => {
    if (!selectedSession) return;
    if (!confirm('대기 중인 커피챗 신청을 취소하시겠습니까?')) return;
    startTransition(async () => {
      const result = await cancelCoffeeChatAction(selectedSession.sessionId);
      if (!result.success) {
        alert(coffeeChatErrorMessage(result.error));
        return;
      }
      await openRoomInPopover(selectedSession);
      syncCaches();
    });
  };

  const viewerAccountId = useMemo(() => {
    if (currentAccountId) return currentAccountId;
    if (!selectedSession) return undefined;
    return selectedSession.viewerRole === 'HOST' ? selectedSession.hostId : selectedSession.guestId;
  }, [currentAccountId, selectedSession]);

  const counterpartLastReadMs = useMemo(() => {
    if (!selectedSession) return null;
    const raw =
      selectedSession.viewerRole === 'HOST'
        ? selectedSession.guestLastReadAt
        : selectedSession.hostLastReadAt;
    return raw ? new Date(raw).getTime() : null;
  }, [selectedSession]);

  const lastReadOwnMessageId = useMemo(
    () => findLastReadOwnMessageId(messages, viewerAccountId, counterpartLastReadMs),
    [messages, viewerAccountId, counterpartLastReadMs]
  );

  const items = sessionPage?.items ?? [];

  return (
    <div ref={containerRef} className="relative">
      <button
        type="button"
        onClick={handleToggle}
        onMouseEnter={handlePrefetch}
        onFocus={handlePrefetch}
        aria-expanded={isOpen}
        aria-haspopup="dialog"
        aria-label={unread > 0 ? `커피챗 (미확인 ${unread}건)` : '커피챗 열기'}
        title="커피챗"
        className={`relative flex h-9 w-9 items-center justify-center rounded-full transition-colors focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500 ${
          isOpen
            ? 'bg-indigo-50 text-indigo-600'
            : 'text-gray-600 hover:bg-gray-100 hover:text-gray-900'
        }`}
      >
        <Coffee className="h-5 w-5" />
        {unread > 0 && (
          <span className="absolute -right-0.5 -top-0.5 flex h-4 min-w-4 items-center justify-center rounded-full bg-indigo-600 px-1 text-[10px] font-bold leading-none text-white ring-2 ring-white">
            {unread > 99 ? '99+' : unread}
          </span>
        )}
      </button>

      {isOpen && (
        <div
          role="dialog"
          aria-label="커피챗 미니 대화창"
          className="absolute right-0 top-full z-50 mt-2 flex w-[calc(100vw-2rem)] max-w-[380px] flex-col overflow-hidden rounded-2xl border border-gray-200/90 bg-white shadow-xl duration-150 animate-in fade-in-0 slide-in-from-top-1 sm:w-[380px]"
        >
          {!selectedSession ? (
            <>
              {/* 1단계: 목록 뷰 */}
              <div className="border-b border-gray-100 px-4 py-3">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-1.5">
                    <Coffee className="h-4 w-4 text-indigo-600" />
                    <span className="text-sm font-bold text-gray-900">커피챗</span>
                  </div>
                  <Link
                    href={PATHS.COFFEE_CHATS}
                    onClick={() => setIsOpen(false)}
                    className="inline-flex items-center gap-1 rounded-lg px-2 py-1 text-xs font-semibold text-gray-500 transition-colors hover:bg-gray-100 hover:text-indigo-600"
                  >
                    <span>대화함 열기</span>
                    <ArrowUpRight className="h-3.5 w-3.5" />
                  </Link>
                </div>

                <div className="mt-2.5 flex items-center gap-1 rounded-lg bg-gray-100/80 p-0.5">
                  {QUICK_FILTERS.map((tab) => (
                    <button
                      key={tab.value}
                      type="button"
                      onClick={() => setFilter(tab.value)}
                      className={`flex-1 rounded-md py-1 text-[11px] font-semibold transition-all ${
                        filter === tab.value
                          ? 'bg-white text-indigo-600 shadow-sm'
                          : 'text-gray-500 hover:text-gray-800'
                      }`}
                    >
                      {tab.label}
                    </button>
                  ))}
                </div>
              </div>

              <div className="h-[360px] overflow-y-auto">
                {isListPending ? (
                  <div className="flex h-full items-center justify-center text-gray-400">
                    <Loader2 className="h-5 w-5 animate-spin" />
                  </div>
                ) : items.length === 0 ? (
                  <div className="flex h-full flex-col items-center justify-center px-6 text-center">
                    <div className="mb-2.5 flex h-10 w-10 items-center justify-center rounded-full bg-indigo-50 text-indigo-600">
                      <Coffee className="h-5 w-5" />
                    </div>
                    <p className="text-sm font-semibold text-gray-900">커피챗 내역이 없습니다</p>
                    <p className="mt-1 break-keep text-xs text-gray-500">
                      관심 있는 블로그에서 1:1 커피챗을 신청해보세요.
                    </p>
                  </div>
                ) : (
                  <ul className="divide-y divide-gray-100">
                    {items.map((item) => {
                      const avatarUrl =
                        getHighResGoogleProfileImage(item.counterpart.pictureUrl, 80) ??
                        '/images/default-profile.png';
                      const badge = statusBadgeMeta(item.status);
                      return (
                        <li key={item.sessionId}>
                          <button
                            type="button"
                            onClick={() => void openRoomInPopover(item)}
                            className={`flex w-full items-start gap-3 px-4 py-3 text-left transition-colors hover:bg-gray-50 ${
                              item.unread ? 'bg-indigo-50/25' : ''
                            }`}
                          >
                            <div className="relative mt-0.5 h-9 w-9 shrink-0 overflow-hidden rounded-full border border-gray-200 bg-gray-100">
                              <Image
                                src={avatarUrl}
                                alt={item.counterpart.displayName}
                                fill
                                sizes="36px"
                                className="object-cover"
                              />
                            </div>
                            <div className="min-w-0 flex-1">
                              <div className="flex items-center justify-between gap-2">
                                <span className="truncate text-xs font-bold text-gray-900">
                                  {item.counterpart.displayName}
                                </span>
                                <span className="shrink-0 text-[10px] text-gray-400">
                                  {formatPostDate(item.lastMessageAt)}
                                </span>
                              </div>
                              <div className="mt-0.5 flex items-center gap-1.5">
                                <span
                                  className={`py-0.2 rounded-full border px-1.5 text-[10px] font-semibold ${badge.className}`}
                                >
                                  {badge.label}
                                </span>
                                <span className="truncate text-[10px] text-gray-400">
                                  {item.blog.slug ? `@${item.blog.slug}` : item.blog.title}
                                </span>
                              </div>
                              <div className="mt-1 flex items-center justify-between gap-2">
                                <p
                                  className={`line-clamp-1 text-xs ${
                                    item.unread ? 'font-semibold text-gray-900' : 'text-gray-500'
                                  }`}
                                >
                                  {item.lastMessagePreview ?? item.applicationMessage}
                                </p>
                                {item.unread && (
                                  <span className="h-2 w-2 shrink-0 rounded-full bg-indigo-600" />
                                )}
                              </div>
                            </div>
                          </button>
                        </li>
                      );
                    })}
                  </ul>
                )}
              </div>

              <div className="border-t border-gray-100 bg-gray-50/70 px-4 py-2.5">
                <Link
                  href={PATHS.COFFEE_CHATS}
                  onClick={() => setIsOpen(false)}
                  className="flex items-center justify-center gap-1 text-xs font-semibold text-gray-600 transition-colors hover:text-indigo-600"
                >
                  <span>전체 대화함에서 보기</span>
                  <ArrowRight className="h-3.5 w-3.5" />
                </Link>
              </div>
            </>
          ) : (
            <>
              {/* 2단계: 미니 대화창 뷰 */}
              <div className="flex items-center justify-between gap-2 border-b border-gray-100 px-3.5 py-3">
                <div className="flex min-w-0 items-center gap-2">
                  <button
                    type="button"
                    onClick={() => setSelectedSession(null)}
                    aria-label="커피챗 목록으로"
                    className="rounded-lg p-1 text-gray-500 transition-colors hover:bg-gray-100 hover:text-gray-900"
                  >
                    <ArrowLeft className="h-4 w-4" />
                  </button>
                  <div className="min-w-0">
                    <div className="flex items-center gap-1.5">
                      <span className="truncate text-xs font-bold text-gray-900">
                        {selectedSession.counterpart.displayName}
                      </span>
                      <span
                        className={`py-0.2 shrink-0 rounded-full border px-1.5 text-[10px] font-semibold ${
                          statusBadgeMeta(selectedSession.status).className
                        }`}
                      >
                        {statusBadgeMeta(selectedSession.status).label}
                      </span>
                    </div>
                    <p className="truncate text-[10px] text-gray-400">
                      {selectedSession.blog.slug
                        ? `@${selectedSession.blog.slug}`
                        : selectedSession.blog.title}
                    </p>
                  </div>
                </div>

                <Link
                  href={`${PATHS.COFFEE_CHATS}?session=${encodeURIComponent(selectedSession.sessionId)}`}
                  onClick={() => setIsOpen(false)}
                  title="전체 화면으로 열기"
                  className="shrink-0 rounded-lg p-1.5 text-gray-400 transition-colors hover:bg-gray-100 hover:text-indigo-600"
                >
                  <ArrowUpRight className="h-4 w-4" />
                </Link>
              </div>

              {selectedSession.status === 'PENDING' && (
                <div className="flex items-center justify-between gap-2 border-b border-amber-100 bg-amber-50/60 px-3.5 py-2">
                  {selectedSession.viewerRole === 'HOST' ? (
                    <>
                      <span className="text-[11px] font-medium text-amber-900">
                        수락하면 대화가 시작됩니다.
                      </span>
                      <div className="flex items-center gap-1.5">
                        <Button
                          type="button"
                          variant="outline"
                          size="sm"
                          disabled={isPending}
                          onClick={handleDecline}
                          className="h-7 px-2 text-[11px]"
                        >
                          <X className="h-3 w-3" />
                          거절
                        </Button>
                        <Button
                          type="button"
                          size="sm"
                          disabled={isPending}
                          onClick={handleAccept}
                          className="h-7 bg-indigo-600 px-2.5 text-[11px] text-white hover:bg-indigo-700"
                        >
                          <Check className="h-3 w-3" />
                          수락
                        </Button>
                      </div>
                    </>
                  ) : (
                    <>
                      <span className="text-[11px] font-medium text-amber-900">
                        블로거의 수락을 기다리고 있습니다.
                      </span>
                      <Button
                        type="button"
                        variant="outline"
                        size="sm"
                        disabled={isPending}
                        onClick={handleCancel}
                        className="h-7 px-2 text-[11px]"
                      >
                        신청 취소
                      </Button>
                    </>
                  )}
                </div>
              )}

              <div className="h-[310px] space-y-3 overflow-y-auto bg-gray-50/50 px-3.5 py-3">
                {isLoadingRoom ? (
                  <div className="flex h-full items-center justify-center text-gray-400">
                    <Loader2 className="h-5 w-5 animate-spin" />
                  </div>
                ) : (
                  <>
                    <div className="rounded-xl border border-indigo-100 bg-white p-3 text-xs shadow-sm">
                      <p className="mb-1 text-[10px] font-bold text-indigo-600">신청 메시지</p>
                      <p className="whitespace-pre-wrap break-keep leading-relaxed text-gray-700">
                        {selectedSession.applicationMessage}
                      </p>
                    </div>

                    {messages.map((msg) => {
                      if (msg.kind === 'SYSTEM') {
                        return (
                          <div key={msg.messageId} className="flex justify-center">
                            <span className="rounded-full border border-gray-200/80 bg-white px-2.5 py-0.5 text-[10px] font-medium text-gray-500">
                              {msg.body}
                            </span>
                          </div>
                        );
                      }

                      const isMine = msg.senderId === viewerAccountId;
                      const showLastRead = msg.messageId === lastReadOwnMessageId;

                      return (
                        <div
                          key={msg.messageId}
                          className={`flex flex-col ${isMine ? 'items-end' : 'items-start'}`}
                        >
                          <div className="flex items-end gap-1.5">
                            {isMine && (
                              <span className="text-[10px] text-gray-400">
                                {formatMessageTime(msg.createdAt)}
                              </span>
                            )}
                            <div
                              className={`max-w-[240px] whitespace-pre-wrap break-words rounded-2xl px-3 py-2 text-xs leading-relaxed shadow-sm ${
                                isMine
                                  ? 'rounded-br-md bg-indigo-600 text-white'
                                  : 'rounded-bl-md border border-gray-200/90 bg-white text-gray-900'
                              }`}
                            >
                              {msg.body}
                            </div>
                            {!isMine && (
                              <span className="text-[10px] text-gray-400">
                                {formatMessageTime(msg.createdAt)}
                              </span>
                            )}
                          </div>
                          {showLastRead && (
                            <span className="mt-0.5 pr-1 text-[10px] font-medium text-gray-400">
                              읽음
                            </span>
                          )}
                        </div>
                      );
                    })}
                    <div ref={bottomRef} />
                  </>
                )}
              </div>

              <div className="border-t border-gray-100 bg-white p-2.5">
                {selectedSession.status === 'ACTIVE' ? (
                  <div className="flex items-center gap-1.5">
                    <input
                      type="text"
                      value={draft}
                      onChange={(e) => setDraft(e.target.value.slice(0, 2000))}
                      onKeyDown={(event) => {
                        if (event.key === 'Enter' && !event.nativeEvent.isComposing) {
                          event.preventDefault();
                          void handleSend();
                        }
                      }}
                      placeholder="메시지 보내기..."
                      className="h-9 min-w-0 flex-1 rounded-xl border border-gray-200 bg-gray-50/70 px-3 text-xs text-gray-900 placeholder:text-gray-400 focus:border-indigo-400 focus:bg-white focus:outline-none"
                    />
                    <Button
                      type="button"
                      size="sm"
                      disabled={isSending || draft.trim().length === 0}
                      onClick={() => void handleSend()}
                      className="h-9 w-9 shrink-0 rounded-xl bg-indigo-600 p-0 text-white hover:bg-indigo-700"
                      aria-label="메시지 전송"
                    >
                      {isSending ? (
                        <Loader2 className="h-3.5 w-3.5 animate-spin" />
                      ) : (
                        <Send className="h-3.5 w-3.5" />
                      )}
                    </Button>
                  </div>
                ) : (
                  <p className="py-1 text-center text-[11px] text-gray-400">
                    {selectedSession.status === 'PENDING'
                      ? '수락 완료 후 메시지를 주고받을 수 있습니다.'
                      : '종료된 대화입니다.'}
                  </p>
                )}
              </div>
            </>
          )}
        </div>
      )}
    </div>
  );
}
