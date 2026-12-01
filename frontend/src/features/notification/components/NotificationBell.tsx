'use client';

import { formatPostDate } from '@/shared/lib/dateFormatUtil';
import { ArrowRight, Bell, CheckCheck, Loader2 } from 'lucide-react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useCallback, useEffect, useRef, useState, useTransition } from 'react';
import { getUnreadCount, markAllReadAction, markReadAction } from '../api/notifications';
import { NotificationEntries, NotificationEntry } from '../types';
import { formatNotificationSentence } from './NotificationList';

/** 별도 푸시 채널 없이 읽지 않은 알림 수를 주기적으로 조회하는 폴링 간격(1분)입니다. (01-rules 전제 2) */
const POLL_MS = 60_000;
/** 드롭다운 미리보기에 노출할 최근 알림 최대 개수입니다. */
const PREVIEW_LIMIT = 6;

interface NotificationBellProps {
  /** 팝오버 오픈 시 게시글 제목·행위자 이름이 결합된 최근 알림 목록을 조회하는 함수입니다. */
  loadNotifications: (cursor?: string | null) => Promise<NotificationEntries>;
}

/**
 * 상단 헤더에 읽지 않은 알림 배지와 최근 알림 드롭다운 팝오버를 렌더링합니다.
 * 클릭 시 즉시 페이지를 이탈하지 않고 최근 알림을 확인·읽음 처리하거나 알림함 전체 페이지로 이동할 수 있습니다.
 */
export default function NotificationBell({ loadNotifications }: NotificationBellProps) {
  const router = useRouter();
  const containerRef = useRef<HTMLDivElement>(null);

  const [unread, setUnread] = useState(0);
  const [isOpen, setIsOpen] = useState(false);
  const [entries, setEntries] = useState<NotificationEntry[] | null>(null);
  const [isLoading, setIsLoading] = useState(false);
  const [isPending, startTransition] = useTransition();

  useEffect(() => {
    let alive = true;
    const ask = async () => {
      const count = await getUnreadCount();
      if (alive && count !== null) setUnread(count);
    };
    void ask();
    const timer = setInterval(ask, POLL_MS);
    return () => {
      alive = false;
      clearInterval(timer);
    };
  }, []);

  const fetchPreview = useCallback(async () => {
    setIsLoading(true);
    try {
      const [result, count] = await Promise.all([loadNotifications(), getUnreadCount()]);
      setEntries(result.entries.slice(0, PREVIEW_LIMIT));
      if (count !== null) setUnread(count);
    } catch {
      setEntries((prev) => prev ?? []);
    } finally {
      setIsLoading(false);
    }
  }, [loadNotifications]);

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
      void fetchPreview();
    }
  };

  const handleSelectEntry = (entry: NotificationEntry) => {
    startTransition(async () => {
      if (!entry.read) {
        await markReadAction(entry.notificationId);
        setEntries((prev) =>
          prev
            ? prev.map((item) =>
                item.notificationId === entry.notificationId ? { ...item, read: true } : item
              )
            : prev
        );
        setUnread((prev) => Math.max(0, prev - 1));
      }
      setIsOpen(false);
      if (entry.post) {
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
        setEntries((prev) => (prev ? prev.map((item) => ({ ...item, read: true })) : prev));
        setUnread(0);
      }
    });
  };

  const hasUnread = unread > 0 || Boolean(entries?.some((item) => !item.read));

  return (
    <div ref={containerRef} className="relative">
      <button
        type="button"
        onClick={handleToggle}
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
          <div className="flex items-center justify-between border-b border-gray-100 px-4 py-3">
            <div className="flex items-center gap-2">
              <span className="text-sm font-bold text-gray-900">알림</span>
              {unread > 0 && (
                <span className="rounded-full bg-indigo-50 px-2 py-0.5 text-[11px] font-semibold text-indigo-600">
                  안 읽음 {unread > 99 ? '99+' : unread}
                </span>
              )}
            </div>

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

          <div className="max-h-80 overflow-y-auto">
            {isLoading && entries === null ? (
              <div className="flex items-center justify-center gap-2 py-12 text-xs text-gray-400">
                <Loader2 className="h-4 w-4 animate-spin text-indigo-500" />
                <span>알림을 불러오는 중입니다...</span>
              </div>
            ) : entries && entries.length > 0 ? (
              <ul className="divide-y divide-gray-100">
                {entries.map((entry) => (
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
              <div className="flex flex-col items-center justify-center px-6 py-10 text-center">
                <div className="mb-2.5 flex h-9 w-9 items-center justify-center rounded-full bg-gray-100 text-gray-400">
                  <Bell className="h-4 w-4" />
                </div>
                <p className="text-xs font-semibold text-gray-700">도착한 알림이 없습니다</p>
                <p className="mt-1 break-keep text-[11px] text-gray-400">
                  새 댓글이나 구독 블로그의 새 글 소식이 이곳에 표시됩니다.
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
