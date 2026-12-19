'use client';

import { formatPostDate } from '@/shared/lib/dateFormatUtil';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowRight, Bell, CheckCheck } from 'lucide-react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useCallback, useEffect, useRef, useState, useTransition } from 'react';
import { getUnreadCount, markAllReadAction, markReadAction } from '../api/notifications';
import { notificationKeys } from '../hooks/keys';
import { NotificationEntries, NotificationEntry } from '../types';
import { formatNotificationSentence } from './NotificationList';

/** 별도 푸시 채널 없이 읽지 않은 알림 수를 주기적으로 조회하는 폴링 간격(1분)입니다. (01-rules 전제 2) */
const POLL_MS = 60_000;
/** 페이지 이동 시 직전 알림 미리보기를 재사용하는 신선도 유지 시간(30초)입니다. */
const PREVIEW_STALE_MS = 30_000;
/** 드롭다운 미리보기에 노출할 최근 알림 최대 개수입니다. */
const PREVIEW_LIMIT = 6;

interface NotificationBellProps {
  /** 팝오버 오픈 시 게시글 제목·행위자 이름이 결합된 최근 알림 목록을 조회하는 함수입니다. */
  loadNotifications: (cursor?: string | null) => Promise<NotificationEntries>;
}

function NotificationPreviewSkeleton() {
  return (
    <ul className="divide-y divide-gray-100" aria-label="알림을 불러오는 중입니다">
      {[0, 1, 2].map((index) => (
        <li key={index} className="flex items-start gap-2.5 px-4 py-3.5">
          <span className="mt-1.5 h-2 w-2 shrink-0 animate-pulse rounded-full bg-gray-200" />
          <div className="min-w-0 flex-1 space-y-2">
            <div className="h-3.5 w-11/12 animate-pulse rounded bg-gray-100" />
            <div className="h-3 w-2/3 animate-pulse rounded bg-gray-100" />
            <div className="h-2.5 w-16 animate-pulse rounded bg-gray-100" />
          </div>
        </li>
      ))}
    </ul>
  );
}

/**
 * 상단 헤더에 읽지 않은 알림 배지와 최근 알림 드롭다운 팝오버를 렌더링합니다.
 * 클릭 시 즉시 페이지를 이탈하지 않고 최근 알림을 확인·읽음 처리하거나 알림함 전체 페이지로 이동할 수 있습니다.
 */
export default function NotificationBell({ loadNotifications }: NotificationBellProps) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const containerRef = useRef<HTMLDivElement>(null);

  const [isOpen, setIsOpen] = useState(false);
  const [activeTab, setActiveTab] = useState<'unread' | 'all'>('unread');
  const [isPending, startTransition] = useTransition();

  const fetchPreviewEntries = useCallback(async () => {
    const result = await loadNotifications();
    return result.entries;
  }, [loadNotifications]);

  const { data: unread = 0, refetch: refetchUnread } = useQuery({
    queryKey: notificationKeys.unreadCount(),
    queryFn: async () => (await getUnreadCount()) ?? 0,
    staleTime: PREVIEW_STALE_MS,
    refetchInterval: POLL_MS,
    refetchOnWindowFocus: false,
  });

  const {
    data: entries,
    isPending: isPreviewPending,
    refetch: refetchPreview,
  } = useQuery({
    queryKey: notificationKeys.preview(),
    queryFn: fetchPreviewEntries,
    enabled: isOpen,
    staleTime: PREVIEW_STALE_MS,
    refetchOnWindowFocus: false,
  });

  // 버튼에 마우스를 올리거나 포커스할 때 미리 조회해 첫 클릭 시 높이 변화를 예방합니다.
  const handlePrefetch = useCallback(() => {
    void queryClient.prefetchQuery({
      queryKey: notificationKeys.preview(),
      queryFn: fetchPreviewEntries,
      staleTime: PREVIEW_STALE_MS,
    });
  }, [fetchPreviewEntries, queryClient]);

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

  const handleToggle = () => {
    const nextOpen = !isOpen;
    setIsOpen(nextOpen);
    if (nextOpen) {
      setActiveTab('unread');
      void refetchPreview();
      void refetchUnread();
    }
  };

  const handleSelectEntry = (entry: NotificationEntry) => {
    startTransition(async () => {
      if (!entry.read) {
        await markReadAction(entry.notificationId);
        queryClient.setQueryData<NotificationEntry[]>(notificationKeys.preview(), (prev) =>
          prev
            ? prev.map((item) =>
                item.notificationId === entry.notificationId ? { ...item, read: true } : item
              )
            : prev
        );
        queryClient.setQueryData<number>(notificationKeys.unreadCount(), (prev = 0) =>
          Math.max(0, prev - 1)
        );
      }
      setIsOpen(false);
      if (entry.coffeeChatId) {
        router.push(`/dashboard/coffee-chats?session=${encodeURIComponent(entry.coffeeChatId)}`);
      } else if (entry.post) {
        router.push(entry.post.href);
      } else {
        router.push('/dashboard/notifications');
      }
    });
  };

  const handleMarkAllRead = () => {
    startTransition(async () => {
      const result = await markAllReadAction();
      if (result.success) {
        queryClient.setQueryData<NotificationEntry[]>(notificationKeys.preview(), (prev) =>
          prev ? prev.map((item) => ({ ...item, read: true })) : prev
        );
        queryClient.setQueryData<number>(notificationKeys.unreadCount(), 0);
      }
    });
  };

  const hasUnread = unread > 0 || Boolean(entries?.some((item) => !item.read));
  const visibleEntries = entries
    ? (activeTab === 'unread' ? entries.filter((item) => !item.read) : entries).slice(
        0,
        PREVIEW_LIMIT
      )
    : undefined;

  return (
    <div ref={containerRef} className="relative">
      <button
        type="button"
        onClick={handleToggle}
        onMouseEnter={handlePrefetch}
        onFocus={handlePrefetch}
        aria-expanded={isOpen}
        aria-haspopup="dialog"
        aria-label={unread > 0 ? `알림 ${unread}개 안 읽음` : '알림 열기'}
        className={`relative flex h-9 w-9 items-center justify-center rounded-full transition-colors focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500 focus-visible:ring-offset-2 ${
          isOpen
            ? 'bg-indigo-50 text-indigo-600'
            : 'text-gray-600 hover:bg-gray-100 hover:text-gray-900'
        }`}
      >
        <Bell className="h-5 w-5" />
        {unread > 0 && (
          <span className="absolute right-0.5 top-0.5 min-w-4 rounded-full bg-red-500 px-1 text-center text-[10px] font-semibold leading-4 text-white">
            {unread > 99 ? '99+' : unread}
          </span>
        )}
      </button>

      {isOpen && (
        <div
          role="dialog"
          aria-label="최근 알림"
          className="absolute -right-11 top-full z-50 mt-2 flex w-[calc(100vw-2rem)] max-w-[360px] flex-col overflow-hidden rounded-2xl border border-gray-200/90 bg-white shadow-xl duration-150 animate-in fade-in-0 slide-in-from-top-1 sm:right-0 sm:w-96 sm:max-w-none"
        >
          <div className="flex h-11 items-center justify-between border-b border-gray-100 px-4">
            <span className="text-sm font-bold text-gray-900">알림</span>

            {hasUnread && (
              <button
                type="button"
                disabled={isPending}
                onClick={handleMarkAllRead}
                className="inline-flex items-center gap-1 rounded-lg px-2 py-1 text-xs font-medium text-gray-500 transition-colors hover:bg-gray-100 hover:text-indigo-600 disabled:opacity-50"
              >
                <CheckCheck className="h-3.5 w-3.5" />
                모두 읽음
              </button>
            )}
          </div>

          <div
            role="tablist"
            aria-label="알림 필터"
            className="flex items-center gap-4 border-b border-gray-100 px-4"
          >
            <button
              type="button"
              role="tab"
              aria-selected={activeTab === 'unread'}
              onClick={() => setActiveTab('unread')}
              className={`inline-flex items-center gap-1.5 border-b-2 py-2.5 text-xs font-semibold transition-colors ${
                activeTab === 'unread'
                  ? 'border-indigo-600 text-indigo-600'
                  : 'border-transparent text-gray-500 hover:text-gray-800'
              }`}
            >
              <span>안 읽음</span>
              {unread > 0 && (
                <span className="rounded-full bg-indigo-50 px-1.5 py-0.5 text-[10px] font-semibold tabular-nums text-indigo-600">
                  {unread > 99 ? '99+' : unread}
                </span>
              )}
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={activeTab === 'all'}
              onClick={() => setActiveTab('all')}
              className={`border-b-2 py-2.5 text-xs font-semibold transition-colors ${
                activeTab === 'all'
                  ? 'border-indigo-600 text-indigo-600'
                  : 'border-transparent text-gray-500 hover:text-gray-800'
              }`}
            >
              전체
            </button>
          </div>

          <div className="max-h-80 min-h-[216px] overflow-y-auto">
            {isPreviewPending && !entries ? (
              <NotificationPreviewSkeleton />
            ) : visibleEntries && visibleEntries.length > 0 ? (
              <ul className="divide-y divide-gray-100">
                {visibleEntries.map((entry) => (
                  <li key={entry.notificationId}>
                    <button
                      type="button"
                      disabled={isPending}
                      onClick={() => handleSelectEntry(entry)}
                      className={`flex w-full items-start gap-2.5 px-4 py-3 text-left transition-colors hover:bg-gray-50 ${
                        entry.read ? 'text-gray-500' : 'bg-indigo-50/25 font-medium text-gray-900'
                      }`}
                    >
                      <span
                        className={`mt-1.5 h-2 w-2 shrink-0 rounded-full ${
                          entry.read ? 'bg-transparent' : 'bg-indigo-600'
                        }`}
                      />
                      <span className="min-w-0 flex-1">
                        <span className="line-clamp-2 break-keep text-[13px] leading-snug">
                          {formatNotificationSentence(entry)}
                        </span>
                        <span className="mt-1 block text-[11px] font-normal text-gray-400">
                          {formatPostDate(entry.createdAt)}
                        </span>
                      </span>
                    </button>
                  </li>
                ))}
              </ul>
            ) : (
              <div className="flex min-h-[216px] flex-col items-center justify-center px-6 py-8 text-center">
                <div className="mb-2.5 flex h-9 w-9 items-center justify-center rounded-full bg-gray-100 text-gray-400">
                  <Bell className="h-4 w-4" />
                </div>
                <p className="text-xs font-semibold text-gray-700">
                  {activeTab === 'unread' ? '읽지 않은 알림이 없습니다' : '도착한 알림이 없습니다'}
                </p>
                <p className="mt-1 break-keep text-[11px] text-gray-400">
                  {activeTab === 'unread' && entries && entries.length > 0
                    ? '모든 알림을 확인했습니다. 지나간 알림은 전체 탭에서 볼 수 있습니다.'
                    : '새 댓글이나 구독 블로그의 새 글 소식이 이곳에 표시됩니다.'}
                </p>
              </div>
            )}
          </div>

          <div className="border-t border-gray-100 bg-gray-50/70 p-2">
            <Link
              href="/dashboard/notifications"
              onClick={() => setIsOpen(false)}
              className="flex w-full items-center justify-center gap-1.5 rounded-xl py-2 text-xs font-semibold text-gray-700 transition-colors hover:bg-white hover:text-indigo-600"
            >
              <span>알림 메뉴로 이동</span>
              <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </div>
        </div>
      )}
    </div>
  );
}
