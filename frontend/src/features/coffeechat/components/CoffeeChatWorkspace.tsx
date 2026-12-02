'use client';

import { useCallback, useEffect, useMemo, useRef, useState, useTransition } from 'react';
import Image from 'next/image';
import Link from 'next/link';
import { useRouter, useSearchParams } from 'next/navigation';
import { useQueryClient } from '@tanstack/react-query';
import {
  ArrowLeft,
  Check,
  CheckCircle2,
  Clock,
  Coffee,
  ExternalLink,
  FileText,
  Loader2,
  Send,
  X,
} from 'lucide-react';
import { PATHS } from '@/shared/constants/paths';
import { formatPostDate } from '@/shared/lib/dateFormatUtil';
import { getHighResGoogleProfileImage } from '@/shared/lib/imageUtil';
import { Button } from '@/shared/ui/button';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/shared/ui/dialog';
import { Textarea } from '@/shared/ui/textarea';
import {
  acceptCoffeeChatAction,
  cancelCoffeeChatAction,
  completeCoffeeChatAction,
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
import {
  CoffeeChatListFilter,
  CoffeeChatMessage,
  CoffeeChatSessionItem,
  CoffeeChatSessionPage,
} from '../types';
import { findLastReadOwnMessageId, formatMessageTime, statusBadgeMeta } from '../utils/chatDisplay';

interface CoffeeChatWorkspaceProps {
  currentAccountId: string;
  initialPage: CoffeeChatSessionPage;
  initialSelectedSession: CoffeeChatSessionItem | null;
  initialMessages: CoffeeChatMessage[];
  initialMessagesCursor: string | null;
}

const FILTER_TABS: { value: CoffeeChatListFilter; label: string }[] = [
  { value: 'ALL', label: '전체' },
  { value: 'ACTIVE', label: '대화 중' },
  { value: 'PENDING', label: '신청 대기' },
  { value: 'CLOSED', label: '종료됨' },
];

function formatFullDateTime(iso: string): string {
  return new Intl.DateTimeFormat('ko-KR', {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  }).format(new Date(iso));
}

export default function CoffeeChatWorkspace({
  currentAccountId,
  initialPage,
  initialSelectedSession,
  initialMessages,
  initialMessagesCursor,
}: CoffeeChatWorkspaceProps) {
  const router = useRouter();
  const searchParams = useSearchParams();
  const queryClient = useQueryClient();

  const [filter, setFilter] = useState<CoffeeChatListFilter>('ALL');
  const [sessions, setSessions] = useState<CoffeeChatSessionItem[]>(initialPage.items);
  const [listCursor, setListCursor] = useState<string | null>(initialPage.nextCursor);
  const [selectedSession, setSelectedSession] = useState<CoffeeChatSessionItem | null>(
    initialSelectedSession
  );
  const [mobileShowDetail, setMobileShowDetail] = useState<boolean>(
    Boolean(searchParams.get('session') && initialSelectedSession)
  );

  // 화면 표시는 오래된 순 -> 최신 순(아래쪽)으로 정렬해 보관합니다.
  const [messages, setMessages] = useState<CoffeeChatMessage[]>(() =>
    [...initialMessages].reverse()
  );
  const [messagesCursor, setMessagesCursor] = useState<string | null>(initialMessagesCursor);
  const [isLoadingRoom, setIsLoadingRoom] = useState(false);

  const [draft, setDraft] = useState('');
  const [isSending, setIsSending] = useState(false);
  const [isActionPending, startActionTransition] = useTransition();

  const [declineOpen, setDeclineOpen] = useState(false);
  const [declineReason, setDeclineReason] = useState('');

  const bottomRef = useRef<HTMLDivElement>(null);
  const selectedIdRef = useRef<string | null>(initialSelectedSession?.sessionId ?? null);
  const filterRef = useRef<CoffeeChatListFilter>('ALL');

  useEffect(() => {
    selectedIdRef.current = selectedSession?.sessionId ?? null;
  }, [selectedSession]);

  useEffect(() => {
    filterRef.current = filter;
  }, [filter]);

  const scrollToBottom = useCallback(() => {
    requestAnimationFrame(() => {
      bottomRef.current?.scrollIntoView({ behavior: 'smooth', block: 'end' });
    });
  }, []);

  const syncUnreadCache = useCallback(() => {
    void queryClient.invalidateQueries({ queryKey: coffeeChatKeys.unreadCount() });
  }, [queryClient]);

  const refreshList = useCallback(async (targetFilter: CoffeeChatListFilter) => {
    try {
      const page = await getMyCoffeeChats(targetFilter);
      setSessions(page.items);
      setListCursor(page.nextCursor);
    } catch {
      // 일시적 조회 실패는 기존 목록을 유지합니다.
    }
  }, []);

  const openSession = useCallback(
    async (sessionId: string, pushUrl = true) => {
      setIsLoadingRoom(true);
      setMobileShowDetail(true);
      if (pushUrl) {
        router.replace(`${PATHS.COFFEE_CHATS}?session=${encodeURIComponent(sessionId)}`, {
          scroll: false,
        });
      }
      try {
        const [detail, messagePage] = await Promise.all([
          getMyCoffeeChatDetail(sessionId),
          getCoffeeChatMessages(sessionId),
        ]);
        if (detail) {
          setSelectedSession({ ...detail, unread: false });
          setMessages([...messagePage.messages].reverse());
          setMessagesCursor(messagePage.nextCursor);
          setSessions((prev) =>
            prev.map((item) => (item.sessionId === sessionId ? { ...detail, unread: false } : item))
          );
          if (detail.unread) {
            await markCoffeeChatReadAction(sessionId);
            syncUnreadCache();
          }
          scrollToBottom();
        }
      } finally {
        setIsLoadingRoom(false);
      }
    },
    [router, scrollToBottom, syncUnreadCache]
  );

  // 초기 진입 시 열려 있는 방이 미읽음 상태면 즉시 읽음 처리합니다.
  useEffect(() => {
    if (initialSelectedSession?.unread) {
      void markCoffeeChatReadAction(initialSelectedSession.sessionId).then(() => {
        setSessions((prev) =>
          prev.map((item) =>
            item.sessionId === initialSelectedSession.sessionId ? { ...item, unread: false } : item
          )
        );
        syncUnreadCache();
      });
    }
  }, [initialSelectedSession, syncUnreadCache]);

  // URL ?session= 파라미터가 알림 클릭 등으로 변경되면 해당 대화방을 로드합니다.
  const urlSessionId = searchParams.get('session');
  useEffect(() => {
    if (urlSessionId && urlSessionId !== selectedIdRef.current) {
      void openSession(urlSessionId, false);
    }
  }, [openSession, urlSessionId]);

  useCoffeeChatStream({
    enabled: true,
    onMessageCreated: (incoming) => {
      const activeId = selectedIdRef.current;
      if (activeId === incoming.sessionId) {
        setMessages((prev) =>
          prev.some((m) => m.messageId === incoming.messageId) ? prev : [...prev, incoming]
        );
        scrollToBottom();
        if (incoming.senderId !== currentAccountId) {
          void markCoffeeChatReadAction(incoming.sessionId).then(syncUnreadCache);
        }
      } else {
        syncUnreadCache();
      }
      void refreshList(filterRef.current);
    },
    onSessionUpdated: ({ sessionId }) => {
      void refreshList(filterRef.current);
      syncUnreadCache();
      if (selectedIdRef.current === sessionId) {
        void Promise.all([getMyCoffeeChatDetail(sessionId), getCoffeeChatMessages(sessionId)]).then(
          ([detail, messagePage]) => {
            if (detail) {
              setSelectedSession(detail);
              setMessages([...messagePage.messages].reverse());
              setMessagesCursor(messagePage.nextCursor);
              scrollToBottom();
            }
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

  const handleFilterChange = (nextFilter: CoffeeChatListFilter) => {
    setFilter(nextFilter);
    startActionTransition(async () => {
      await refreshList(nextFilter);
    });
  };

  const handleLoadMoreSessions = () => {
    if (!listCursor) return;
    startActionTransition(async () => {
      const next = await getMyCoffeeChats(filter, listCursor);
      setSessions((prev) => [...prev, ...next.items]);
      setListCursor(next.nextCursor);
    });
  };

  const handleLoadOlderMessages = async () => {
    if (!selectedSession || !messagesCursor) return;
    const older = await getCoffeeChatMessages(selectedSession.sessionId, messagesCursor);
    const orderedOlder = [...older.messages].reverse();
    setMessages((prev) => {
      const existingIds = new Set(prev.map((m) => m.messageId));
      return [...orderedOlder.filter((m) => !existingIds.has(m.messageId)), ...prev];
    });
    setMessagesCursor(older.nextCursor);
  };

  const handleSendMessage = async () => {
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
    void refreshList(filter);
  };

  const handleAccept = () => {
    if (!selectedSession) return;
    startActionTransition(async () => {
      const result = await acceptCoffeeChatAction(selectedSession.sessionId);
      if (!result.success) {
        alert(coffeeChatErrorMessage(result.error));
        return;
      }
      await openSession(selectedSession.sessionId, false);
      await refreshList(filter);
      syncUnreadCache();
    });
  };

  const handleConfirmDecline = () => {
    if (!selectedSession) return;
    startActionTransition(async () => {
      const result = await declineCoffeeChatAction(selectedSession.sessionId, declineReason);
      if (!result.success) {
        alert(coffeeChatErrorMessage(result.error));
        return;
      }
      setDeclineOpen(false);
      setDeclineReason('');
      await openSession(selectedSession.sessionId, false);
      await refreshList(filter);
      syncUnreadCache();
    });
  };

  const handleCancel = () => {
    if (!selectedSession) return;
    if (!confirm('대기 중인 커피챗 신청을 취소하시겠습니까?')) return;
    startActionTransition(async () => {
      const result = await cancelCoffeeChatAction(selectedSession.sessionId);
      if (!result.success) {
        alert(coffeeChatErrorMessage(result.error));
        return;
      }
      await openSession(selectedSession.sessionId, false);
      await refreshList(filter);
      syncUnreadCache();
    });
  };

  const handleComplete = () => {
    if (!selectedSession) return;
    const promptMessage =
      selectedSession.viewerRole === 'HOST'
        ? '이 커피챗을 종료하시겠습니까? 종료 후에도 이전 대화 기록은 읽기 전용으로 유지됩니다.'
        : '상담을 마무리하시겠습니까? 마무리 후에도 이전 대화 기록은 언제든 다시 열람할 수 있습니다.';
    if (!confirm(promptMessage)) return;

    startActionTransition(async () => {
      const result = await completeCoffeeChatAction(selectedSession.sessionId);
      if (!result.success) {
        alert(coffeeChatErrorMessage(result.error));
        return;
      }
      await openSession(selectedSession.sessionId, false);
      await refreshList(filter);
      syncUnreadCache();
    });
  };

  const counterpartLastReadMs = useMemo(() => {
    if (!selectedSession) return null;
    const raw =
      selectedSession.viewerRole === 'HOST'
        ? selectedSession.guestLastReadAt
        : selectedSession.hostLastReadAt;
    return raw ? new Date(raw).getTime() : null;
  }, [selectedSession]);

  const lastReadOwnMessageId = useMemo(
    () => findLastReadOwnMessageId(messages, currentAccountId, counterpartLastReadMs),
    [messages, currentAccountId, counterpartLastReadMs]
  );

  return (
    <div className="flex h-[calc(100dvh-9.5rem)] max-h-[820px] min-h-[560px] w-full flex-col">
      <div className="flex min-h-0 flex-1 overflow-hidden rounded-2xl border border-gray-200/90 bg-white shadow-sm">
        {/* 좌측 패널: 커피챗 세션 목록 */}
        <aside
          className={`${
            mobileShowDetail ? 'hidden md:flex' : 'flex'
          } w-full shrink-0 flex-col border-r border-gray-200/80 bg-white md:w-80 lg:w-96`}
        >
          <div className="border-b border-gray-100 px-5 py-4">
            <div className="flex items-center gap-2">
              <Coffee className="h-5 w-5 text-indigo-600" />
              <h1 className="text-lg font-bold tracking-tight text-gray-900">커피챗</h1>
            </div>
            <div className="mt-3 flex items-center gap-1 rounded-xl bg-gray-100/80 p-1">
              {FILTER_TABS.map((tab) => (
                <button
                  key={tab.value}
                  type="button"
                  onClick={() => handleFilterChange(tab.value)}
                  className={`flex-1 rounded-lg px-2 py-1.5 text-xs font-semibold transition-all ${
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

          <div className="min-h-0 flex-1 overflow-y-auto">
            {sessions.length === 0 ? (
              <div className="flex h-full flex-col items-center justify-center px-6 py-12 text-center">
                <div className="mb-3 flex h-11 w-11 items-center justify-center rounded-full bg-indigo-50 text-indigo-600">
                  <Coffee className="h-5 w-5" />
                </div>
                <p className="text-sm font-semibold text-gray-900">커피챗 내역이 없습니다</p>
                <p className="mt-1 break-keep text-xs leading-relaxed text-gray-500">
                  관심 있는 블로그에서 커피챗을 신청하거나 내 블로그 설정에서 커피챗 받기를
                  켜보세요.
                </p>
              </div>
            ) : (
              <ul className="divide-y divide-gray-100">
                {sessions.map((item) => {
                  const active = selectedSession?.sessionId === item.sessionId;
                  const avatarUrl =
                    getHighResGoogleProfileImage(item.counterpart.pictureUrl, 96) ??
                    '/images/default-profile.png';
                  const badge = statusBadgeMeta(item.status);
                  return (
                    <li key={item.sessionId}>
                      <button
                        type="button"
                        onClick={() => void openSession(item.sessionId)}
                        className={`flex w-full items-start gap-3 px-4 py-3.5 text-left transition-colors ${
                          active
                            ? 'bg-indigo-50/60'
                            : item.unread
                              ? 'bg-indigo-50/20 hover:bg-gray-50'
                              : 'hover:bg-gray-50'
                        }`}
                      >
                        <div className="relative mt-0.5 h-10 w-10 shrink-0 overflow-hidden rounded-full border border-gray-200 bg-gray-100">
                          <Image
                            src={avatarUrl}
                            alt={item.counterpart.displayName}
                            fill
                            sizes="40px"
                            className="object-cover"
                          />
                        </div>

                        <div className="min-w-0 flex-1">
                          <div className="flex items-center justify-between gap-2">
                            <div className="flex min-w-0 items-center gap-1.5">
                              <span className="truncate text-sm font-bold text-gray-900">
                                {item.counterpart.displayName}
                              </span>
                              <span
                                className={`shrink-0 rounded px-1.5 py-0.5 text-[10px] font-semibold ${
                                  item.viewerRole === 'HOST'
                                    ? 'bg-indigo-50 text-indigo-600'
                                    : 'bg-slate-100 text-slate-600'
                                }`}
                              >
                                {item.viewerRole === 'HOST' ? '받은 신청' : '보낸 신청'}
                              </span>
                            </div>
                            <span className="shrink-0 text-[11px] text-gray-400">
                              {formatPostDate(item.lastMessageAt)}
                            </span>
                          </div>

                          <div className="mt-0.5 flex items-center gap-1.5">
                            <span
                              className={`py-0.2 inline-flex rounded-full border px-1.5 text-[10px] font-semibold ${badge.className}`}
                            >
                              {badge.label}
                            </span>
                            <span className="truncate text-[11px] text-gray-400">
                              {item.blog.slug ? `@${item.blog.slug}` : item.blog.title}
                            </span>
                          </div>

                          <div className="mt-1.5 flex items-center justify-between gap-2">
                            <p
                              className={`line-clamp-1 text-xs ${
                                item.unread ? 'font-semibold text-gray-900' : 'text-gray-500'
                              }`}
                            >
                              {item.lastMessagePreview ?? item.applicationMessage}
                            </p>
                            {item.unread && (
                              <span className="h-2.5 w-2.5 shrink-0 rounded-full bg-indigo-600" />
                            )}
                          </div>
                        </div>
                      </button>
                    </li>
                  );
                })}
              </ul>
            )}

            {listCursor && (
              <div className="p-3">
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  disabled={isActionPending}
                  onClick={handleLoadMoreSessions}
                  className="w-full text-xs"
                >
                  목록 더 보기
                </Button>
              </div>
            )}
          </div>
        </aside>

        {/* 우측 패널: 선택된 대화창 */}
        <section
          className={`${
            mobileShowDetail ? 'flex' : 'hidden md:flex'
          } min-w-0 flex-1 flex-col bg-gray-50/40`}
        >
          {!selectedSession ? (
            <div className="flex flex-1 flex-col items-center justify-center px-6 text-center">
              <div className="mb-3 flex h-12 w-12 items-center justify-center rounded-2xl bg-white text-indigo-600 shadow-sm ring-1 ring-gray-200/80">
                <Coffee className="h-6 w-6" />
              </div>
              <h2 className="text-base font-bold text-gray-900">대화방을 선택해주세요</h2>
              <p className="mt-1 max-w-xs break-keep text-xs leading-relaxed text-gray-500">
                왼쪽 목록에서 커피챗을 선택하면 신청 내용과 대화를 확인하고 실시간으로 메시지를
                주고받을 수 있습니다.
              </p>
            </div>
          ) : (
            <>
              {/* 대화방 상단 헤더 */}
              <div className="flex flex-wrap items-center justify-between gap-3 border-b border-gray-200/80 bg-white px-4 py-3.5 sm:px-6">
                <div className="flex min-w-0 items-center gap-3">
                  <button
                    type="button"
                    onClick={() => setMobileShowDetail(false)}
                    aria-label="목록으로 돌아가기"
                    className="rounded-lg p-1.5 text-gray-500 hover:bg-gray-100 md:hidden"
                  >
                    <ArrowLeft className="h-5 w-5" />
                  </button>

                  <div className="relative h-10 w-10 shrink-0 overflow-hidden rounded-full border border-gray-200 bg-gray-100">
                    <Image
                      src={
                        getHighResGoogleProfileImage(selectedSession.counterpart.pictureUrl, 96) ??
                        '/images/default-profile.png'
                      }
                      alt={selectedSession.counterpart.displayName}
                      fill
                      sizes="40px"
                      className="object-cover"
                    />
                  </div>

                  <div className="min-w-0">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="truncate text-sm font-bold text-gray-900 sm:text-base">
                        {selectedSession.counterpart.displayName}
                      </span>
                      <span
                        className={`inline-flex rounded-full border px-2 py-0.5 text-[11px] font-semibold ${
                          statusBadgeMeta(selectedSession.status).className
                        }`}
                      >
                        {statusBadgeMeta(selectedSession.status).label}
                      </span>
                    </div>
                    {selectedSession.blog.slug ? (
                      <Link
                        href={`/@${selectedSession.blog.slug}`}
                        className="inline-flex items-center gap-1 text-xs text-gray-500 transition-colors hover:text-indigo-600"
                      >
                        <span>
                          {selectedSession.blog.title} (@{selectedSession.blog.slug})
                        </span>
                        <ExternalLink className="h-3 w-3" />
                      </Link>
                    ) : (
                      <span className="text-xs text-gray-400">{selectedSession.blog.title}</span>
                    )}
                  </div>
                </div>

                {/* 상태별 우측 상단 액션 버튼 */}
                <div className="flex shrink-0 items-center gap-2">
                  {selectedSession.status === 'PENDING' &&
                    selectedSession.viewerRole === 'HOST' && (
                      <>
                        <Button
                          type="button"
                          variant="outline"
                          size="sm"
                          disabled={isActionPending}
                          onClick={() => setDeclineOpen(true)}
                          className="text-xs text-gray-700"
                        >
                          <X className="h-3.5 w-3.5" />
                          <span>거절</span>
                        </Button>
                        <Button
                          type="button"
                          size="sm"
                          disabled={isActionPending}
                          onClick={handleAccept}
                          className="bg-indigo-600 text-xs text-white hover:bg-indigo-700"
                        >
                          <Check className="h-3.5 w-3.5" />
                          <span>수락하기</span>
                        </Button>
                      </>
                    )}

                  {selectedSession.status === 'PENDING' &&
                    selectedSession.viewerRole === 'GUEST' && (
                      <Button
                        type="button"
                        variant="outline"
                        size="sm"
                        disabled={isActionPending}
                        onClick={handleCancel}
                        className="text-xs text-gray-700"
                      >
                        신청 취소
                      </Button>
                    )}

                  {selectedSession.status === 'ACTIVE' && (
                    <Button
                      type="button"
                      variant="outline"
                      size="sm"
                      disabled={isActionPending}
                      onClick={handleComplete}
                      className="border-gray-300 text-xs font-semibold text-gray-700 hover:bg-gray-100"
                    >
                      <CheckCircle2 className="h-3.5 w-3.5 text-indigo-600" />
                      <span>
                        {selectedSession.viewerRole === 'HOST' ? '커피챗 종료' : '상담 마무리'}
                      </span>
                    </Button>
                  )}
                </div>
              </div>

              {/* 대화 메시지 타임라인 */}
              <div className="min-h-0 flex-1 space-y-4 overflow-y-auto px-4 py-5 sm:px-6">
                {isLoadingRoom ? (
                  <div className="flex items-center justify-center py-12 text-gray-400">
                    <Loader2 className="h-6 w-6 animate-spin" />
                  </div>
                ) : (
                  <>
                    {/* 상단 고정 커피챗 신청 맥락 카드 */}
                    <div className="rounded-2xl border border-indigo-100 bg-white p-4 shadow-sm sm:p-5">
                      <div className="flex flex-wrap items-center justify-between gap-2 border-b border-gray-100 pb-3">
                        <span className="inline-flex items-center gap-1.5 text-xs font-bold text-indigo-600">
                          <Coffee className="h-3.5 w-3.5" />
                          <span>커피챗 신청서</span>
                        </span>
                        <span className="text-[11px] text-gray-400">
                          {formatFullDateTime(selectedSession.createdAt)}
                        </span>
                      </div>

                      {selectedSession.originPost && selectedSession.blog.slug && (
                        <Link
                          href={`/@${selectedSession.blog.slug}/${encodeURIComponent(selectedSession.originPost.slug)}`}
                          className="mt-3 flex items-center justify-between gap-2 rounded-xl border border-gray-200/80 bg-gray-50/80 px-3.5 py-2.5 text-xs text-gray-700 transition-colors hover:border-indigo-200 hover:bg-indigo-50/40"
                        >
                          <span className="flex min-w-0 items-center gap-2">
                            <FileText className="h-4 w-4 shrink-0 text-indigo-500" />
                            <span className="truncate">
                              읽은 게시글:{' '}
                              <strong className="font-semibold text-gray-900">
                                {selectedSession.originPost.title}
                              </strong>
                            </span>
                          </span>
                          <ExternalLink className="h-3.5 w-3.5 shrink-0 text-gray-400" />
                        </Link>
                      )}

                      <p className="mt-3 whitespace-pre-wrap break-keep text-sm leading-relaxed text-gray-800">
                        {selectedSession.applicationMessage}
                      </p>

                      {selectedSession.status === 'PENDING' && (
                        <div className="mt-3 flex items-center gap-1.5 text-[11px] text-amber-700">
                          <Clock className="h-3.5 w-3.5 shrink-0" />
                          <span>
                            응답 기한: {formatFullDateTime(selectedSession.expiresAt)} (미응답 시
                            자동 만료)
                          </span>
                        </div>
                      )}

                      {selectedSession.status === 'DECLINED' && selectedSession.declineReason && (
                        <div className="mt-3 rounded-xl border border-rose-100 bg-rose-50/60 px-3.5 py-2.5 text-xs text-rose-800">
                          <span className="font-semibold">거절 사유: </span>
                          <span className="whitespace-pre-wrap">
                            {selectedSession.declineReason}
                          </span>
                        </div>
                      )}
                    </div>

                    {messagesCursor && (
                      <div className="flex justify-center">
                        <Button
                          type="button"
                          variant="outline"
                          size="sm"
                          onClick={() => void handleLoadOlderMessages()}
                          className="rounded-full bg-white text-xs"
                        >
                          이전 대화 더 불러오기
                        </Button>
                      </div>
                    )}

                    {/* 채팅 메시지 목록 */}
                    {messages.map((msg) => {
                      if (msg.kind === 'SYSTEM') {
                        return (
                          <div key={msg.messageId} className="flex justify-center py-1">
                            <span className="rounded-full border border-gray-200/80 bg-white px-3.5 py-1 text-xs font-medium text-gray-500 shadow-sm">
                              {msg.body}
                            </span>
                          </div>
                        );
                      }

                      const isMine = msg.senderId === currentAccountId;
                      const showLastRead = msg.messageId === lastReadOwnMessageId;

                      return (
                        <div
                          key={msg.messageId}
                          className={`flex flex-col ${isMine ? 'items-end' : 'items-start'}`}
                        >
                          <div className="flex items-end gap-2">
                            {isMine && (
                              <span className="text-[10px] text-gray-400">
                                {formatMessageTime(msg.createdAt)}
                              </span>
                            )}

                            <div
                              className={`max-w-[78%] whitespace-pre-wrap break-words rounded-2xl px-4 py-2.5 text-sm leading-relaxed shadow-sm sm:max-w-[70%] ${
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
                            <span className="mt-1 pr-1 text-[11px] font-medium text-gray-400">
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

              {/* 하단 메시지 입력창 또는 상태 안내 배너 */}
              <div className="border-t border-gray-200/80 bg-white p-3.5 sm:px-5 sm:py-4">
                {selectedSession.status === 'ACTIVE' ? (
                  <div className="flex items-end gap-2.5">
                    <Textarea
                      value={draft}
                      onChange={(e) => setDraft(e.target.value.slice(0, 2000))}
                      onKeyDown={(event) => {
                        if (
                          event.key === 'Enter' &&
                          !event.shiftKey &&
                          !event.nativeEvent.isComposing
                        ) {
                          event.preventDefault();
                          void handleSendMessage();
                        }
                      }}
                      rows={2}
                      placeholder="메시지를 입력하세요 (Enter로 전송, Shift+Enter로 줄바꿈)"
                      className="min-h-[44px] resize-none rounded-xl bg-gray-50/70 focus:bg-white"
                    />
                    <Button
                      type="button"
                      disabled={isSending || draft.trim().length === 0}
                      onClick={() => void handleSendMessage()}
                      className="h-11 shrink-0 rounded-xl bg-indigo-600 px-4 text-white hover:bg-indigo-700"
                    >
                      {isSending ? (
                        <Loader2 className="h-4 w-4 animate-spin" />
                      ) : (
                        <Send className="h-4 w-4" />
                      )}
                      <span className="hidden sm:inline">전송</span>
                    </Button>
                  </div>
                ) : selectedSession.status === 'PENDING' ? (
                  <p className="py-1 text-center text-xs font-medium text-gray-500">
                    {selectedSession.viewerRole === 'HOST'
                      ? '상단에서 신청을 수락하면 1:1 대화가 시작됩니다.'
                      : '블로거가 신청을 수락하면 메시지를 보낼 수 있습니다.'}
                  </p>
                ) : (
                  <p className="py-1 text-center text-xs font-medium text-gray-500">
                    종료된 커피챗입니다. 이전 대화 내용은 언제든 다시 열람할 수 있습니다.
                  </p>
                )}
              </div>
            </>
          )}
        </section>
      </div>

      {/* 호스트 거절 사유 입력 모달 */}
      <Dialog open={declineOpen} onOpenChange={setDeclineOpen}>
        <DialogContent className="max-w-md">
          <DialogHeader>
            <DialogTitle>커피챗 신청 거절</DialogTitle>
            <DialogDescription className="break-keep">
              거절 사유를 간단히 남기실 수 있습니다(선택). 입력한 사유는 신청자에게 표시됩니다.
            </DialogDescription>
          </DialogHeader>
          <Textarea
            value={declineReason}
            onChange={(e) => setDeclineReason(e.target.value.slice(0, 300))}
            rows={3}
            placeholder="예: 현재 일정이 바빠 상담이 어렵습니다. 관심 가져주셔서 감사합니다!"
          />
          <DialogFooter>
            <Button
              type="button"
              variant="outline"
              disabled={isActionPending}
              onClick={() => setDeclineOpen(false)}
            >
              취소
            </Button>
            <Button
              type="button"
              variant="destructive"
              disabled={isActionPending}
              onClick={handleConfirmDecline}
            >
              거절 확정
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
