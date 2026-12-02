'use client';

import { formatPostDate } from '@/shared/lib/dateFormatUtil';
import { Button } from '@/shared/ui/button';
import { useQueryClient } from '@tanstack/react-query';
import { Bell, CheckCheck } from 'lucide-react';
import { useRouter } from 'next/navigation';
import { useState, useTransition } from 'react';
import { markAllReadAction, markReadAction } from '../api/notifications';
import { notificationKeys } from '../hooks/keys';
import { NotificationEntries, NotificationEntry } from '../types';

interface NotificationListProps {
  initial: NotificationEntries;
  /** 다음 알림 페이지를 불러오는 서버 액션입니다. */
  loadMore: (cursor: string) => Promise<NotificationEntries>;
}

/** 알림 항목을 사용자에게 보여줄 한국어 문장으로 변환합니다. */
export function formatNotificationSentence(entry: NotificationEntry): string {
  const who = entry.actorName ?? '알 수 없는 회원';
  if (entry.kind === 'COFFEE_CHAT_REQUESTED') {
    return entry.post
      ? `${who}님이 '${entry.post.title}' 글을 읽고 커피챗을 신청했습니다.`
      : `${who}님이 커피챗 대화를 신청했습니다.`;
  }
  if (entry.kind === 'COFFEE_CHAT_ACCEPTED') {
    return `${who}님이 커피챗 신청을 수락했습니다. 대화를 시작해보세요.`;
  }
  if (entry.kind === 'COFFEE_CHAT_DECLINED') {
    return `${who}님이 커피챗 신청을 거절했습니다.`;
  }

  // 비공개 전환되었거나 삭제된 게시글은 제목을 노출하지 않습니다.
  if (!entry.post) return '지금은 볼 수 없는 글에 대한 알림입니다.';
  const what = `'${entry.post.title}'`;
  switch (entry.kind) {
    case 'NEW_POST':
      return `구독한 블로그에 새 글 ${what}이(가) 올라왔습니다.`;
    case 'COMMENT_ON_POST':
      return `${who}님이 ${what}에 댓글을 남겼습니다.`;
    case 'REPLY_TO_COMMENT':
      return `${who}님이 ${what}의 내 댓글에 답글을 남겼습니다.`;
  }
}

/** 최신순으로 알림 목록을 표시하며, 알림을 열면 읽음 처리 후 대상 글로 이동합니다. (notification 01-rules 흐름 3) */
export default function NotificationList({ initial, loadMore }: NotificationListProps) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const [entries, setEntries] = useState(initial.entries);
  const [cursor, setCursor] = useState(initial.nextCursor);
  const [isPending, startTransition] = useTransition();

  const open = (entry: NotificationEntry) =>
    startTransition(async () => {
      if (!entry.read) {
        await markReadAction(entry.notificationId);
        setEntries((list) =>
          list.map((e) => (e.notificationId === entry.notificationId ? { ...e, read: true } : e))
        );
        void queryClient.invalidateQueries({ queryKey: notificationKeys.all });
      }
      if (entry.coffeeChatId) {
        router.push(`/dashboard/coffee-chats?session=${encodeURIComponent(entry.coffeeChatId)}`);
      } else if (entry.post) {
        router.push(entry.post.href);
      }
    });

  const readAll = () =>
    startTransition(async () => {
      const result = await markAllReadAction();
      if (result.success) {
        setEntries((list) => list.map((e) => ({ ...e, read: true })));
        queryClient.setQueryData<number>(notificationKeys.unreadCount(), 0);
        queryClient.setQueryData<NotificationEntry[]>(notificationKeys.preview(), (prev) =>
          prev ? prev.map((item) => ({ ...item, read: true })) : prev
        );
      }
    });

  const more = () =>
    startTransition(async () => {
      if (!cursor) return;
      const next = await loadMore(cursor);
      setEntries((list) => [...list, ...next.entries]);
      setCursor(next.nextCursor);
    });

  if (entries.length === 0) {
    return (
      <div className="flex flex-col items-center justify-center rounded-2xl border border-dashed border-gray-200 bg-white px-6 py-16 text-center">
        <div className="mb-3 flex h-11 w-11 items-center justify-center rounded-full bg-indigo-50 text-indigo-600">
          <Bell className="h-5 w-5" />
        </div>
        <h2 className="text-base font-semibold text-gray-900">도착한 알림이 없습니다</h2>
        <p className="mt-1 max-w-sm break-keep text-xs text-gray-500">
          내 글에 새 댓글이 달리거나 구독한 블로그에 새 글이 발행되면 이곳에 표시됩니다.
        </p>
      </div>
    );
  }

  return (
    <div className="space-y-4">
      <div className="flex justify-end">
        <Button
          variant="outline"
          size="sm"
          className="rounded-xl"
          disabled={isPending || entries.every((e) => e.read)}
          onClick={readAll}
        >
          <CheckCheck className="h-4 w-4" />
          모두 읽음 처리
        </Button>
      </div>
      <ul className="divide-y divide-gray-100 overflow-hidden rounded-2xl border border-gray-200/80 bg-white shadow-sm">
        {entries.map((entry) => (
          <li key={entry.notificationId}>
            <button
              type="button"
              className={`flex w-full items-start gap-3 px-5 py-4 text-left transition-colors hover:bg-gray-50 ${
                entry.read ? 'text-gray-500' : 'bg-indigo-50/25 font-medium text-gray-900'
              }`}
              disabled={isPending}
              onClick={() => open(entry)}
            >
              <span
                className={`mt-2 h-2 w-2 shrink-0 rounded-full ${
                  entry.read ? 'bg-transparent' : 'bg-indigo-600'
                }`}
              />
              <span className="min-w-0 flex-1">
                <span className="block break-keep text-sm">
                  {formatNotificationSentence(entry)}
                </span>
                <span className="mt-0.5 block text-xs font-normal text-gray-400">
                  {formatPostDate(entry.createdAt)}
                </span>
              </span>
            </button>
          </li>
        ))}
      </ul>
      {cursor && (
        <Button
          variant="outline"
          className="w-full rounded-xl bg-white"
          disabled={isPending}
          onClick={more}
        >
          알림 더 보기
        </Button>
      )}
    </div>
  );
}
