'use client';

import { PATHS } from '@/shared/constants/paths';
import { formatPostDate } from '@/shared/lib/dateFormatUtil';
import { Button } from '@/shared/ui/button';
import { ArrowUpRight, Bookmark } from 'lucide-react';
import Link from 'next/link';
import { useState, useTransition } from 'react';
import { unsubscribeAction } from '../api/interactions';
import { interactionErrorMessage } from '../errors';
import { SubscribedBlog } from '../types';

/** 회원이 구독 중인 블로그 목록과 구독 취소 버튼을 렌더링합니다. */
export default function SubscriptionList({ subscriptions }: { subscriptions: SubscribedBlog[] }) {
  const [isPending, startTransition] = useTransition();
  const [error, setError] = useState<string | null>(null);

  if (subscriptions.length === 0) {
    return (
      <div className="flex flex-col items-center justify-center rounded-2xl border border-dashed border-gray-200 bg-white px-6 py-16 text-center">
        <div className="mb-3 flex h-11 w-11 items-center justify-center rounded-full bg-indigo-50 text-indigo-600">
          <Bookmark className="h-5 w-5" />
        </div>
        <h2 className="text-base font-semibold text-gray-900">구독 중인 블로그가 없습니다</h2>
        <p className="mt-1 max-w-sm break-keep text-xs text-gray-500">
          홈 피드에서 마음에 드는 글을 찾아 블로그를 구독해 보세요.
        </p>
        <Link
          href={PATHS.HOME}
          className="mt-5 inline-flex items-center gap-1 rounded-xl border border-gray-200 bg-white px-4 py-2 text-xs font-medium text-gray-700 transition hover:bg-gray-50"
        >
          홈 피드 둘러보기
          <ArrowUpRight className="h-3.5 w-3.5" />
        </Link>
      </div>
    );
  }

  const unsubscribe = (slug: string) => {
    setError(null);
    startTransition(async () => {
      const result = await unsubscribeAction(slug);
      if (!result.success) {
        setError(
          interactionErrorMessage(result.error) ?? '구독 취소에 실패했습니다. 다시 시도해 주세요.'
        );
      }
    });
  };

  return (
    <div className="space-y-3">
      {error && (
        <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-2.5 text-xs font-medium text-red-600">
          {error}
        </div>
      )}
      <ul className="divide-y divide-gray-100 overflow-hidden rounded-2xl border border-gray-200/80 bg-white shadow-sm">
        {subscriptions.map((subscription) => (
          <li
            key={subscription.blogId}
            className="flex items-center justify-between gap-4 px-5 py-4 transition-colors hover:bg-gray-50/70"
          >
            <div className="min-w-0">
              <Link
                href={`/@${subscription.slug}`}
                className="inline-flex items-center gap-1 text-sm font-semibold text-gray-900 transition-colors hover:text-indigo-600"
              >
                <span>@{subscription.slug}</span>
                <ArrowUpRight className="h-3.5 w-3.5 text-gray-400" />
              </Link>
              <p className="mt-0.5 text-xs text-gray-500">
                {formatPostDate(subscription.subscribedAt)}부터 구독 중
              </p>
            </div>
            <Button
              variant="outline"
              size="sm"
              className="rounded-xl"
              disabled={isPending}
              onClick={() => unsubscribe(subscription.slug)}
            >
              구독 취소
            </Button>
          </li>
        ))}
      </ul>
    </div>
  );
}
