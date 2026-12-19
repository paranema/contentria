'use client';

import LoginPromptDialog from '@/shared/components/LoginPromptDialog';
import { Button } from '@/shared/ui/button';
import { BellPlus, BellRing, Users } from 'lucide-react';
import { useState, useTransition } from 'react';
import { subscribeAction, unsubscribeAction } from '../api/interactions';
import { interactionErrorMessage } from '../errors';

/** 현재 열람자 유형(비로그인 독자, 블로그 소유자, 일반 로그인 회원)입니다. */
export type Viewer = 'anonymous' | 'owner' | 'member';

interface SubscribeButtonProps {
  blogSlug: string;
  viewer: Viewer;
  initialSubscribed: boolean;
  initialCount: number;
  /** 로그인 완료 후 돌아올 경로입니다. 지정하지 않으면 블로그 홈(`/@blogSlug`)으로 이동합니다. */
  loginRedirect?: string;
}

/** 타인의 블로그를 구독하거나 구독 취소하는 버튼을 렌더링합니다. (interaction 01-rules 흐름 1) */
export default function SubscribeButton({
  blogSlug,
  viewer,
  initialSubscribed,
  initialCount,
  loginRedirect,
}: SubscribeButtonProps) {
  const [subscribed, setSubscribed] = useState(initialSubscribed);
  const [count, setCount] = useState(initialCount);
  const [loginPromptOpen, setLoginPromptOpen] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [isPending, startTransition] = useTransition();

  const redirectPath = loginRedirect ?? `/@${blogSlug}`;

  const subscriberLabel = (
    <span className="inline-flex items-center gap-1.5 text-xs font-medium text-gray-500">
      <Users className="h-3.5 w-3.5 text-gray-400" />
      <span>
        구독자 <span className="tabular-nums text-gray-700">{count.toLocaleString()}</span>명
      </span>
    </span>
  );

  if (viewer === 'owner') {
    return (
      <div className="inline-flex items-center rounded-full border border-gray-200/80 bg-white px-3 py-1">
        {subscriberLabel}
      </div>
    );
  }

  if (viewer === 'anonymous') {
    return (
      <>
        <div className="flex flex-col items-center gap-2">
          <Button
            type="button"
            size="sm"
            onClick={() => setLoginPromptOpen(true)}
            className="w-full min-w-[116px] bg-indigo-600 text-white hover:bg-indigo-700"
          >
            <BellPlus className="h-4 w-4" />
            구독하기
          </Button>
          {subscriberLabel}
        </div>

        <LoginPromptDialog
          open={loginPromptOpen}
          onOpenChange={setLoginPromptOpen}
          description="로그인한 회원만 블로그를 구독하고 새 글 알림을 받을 수 있습니다. 로그인하시겠습니까?"
          loginRedirect={redirectPath}
        />
      </>
    );
  }

  const toggle = () =>
    startTransition(async () => {
      setErrorMessage(null);
      const result = subscribed
        ? await unsubscribeAction(blogSlug)
        : await subscribeAction(blogSlug);
      if (!result.success) {
        setErrorMessage(interactionErrorMessage(result.error));
        return;
      }
      setCount((previous) => previous + (subscribed ? -1 : 1));
      setSubscribed(!subscribed);
    });

  return (
    <div className="flex flex-col items-center gap-2">
      <Button
        type="button"
        size="sm"
        variant={subscribed ? 'outline' : 'default'}
        className={`w-full min-w-[116px] ${
          subscribed
            ? 'border-indigo-200 bg-indigo-50/60 text-indigo-700 hover:bg-indigo-100/70'
            : 'bg-indigo-600 text-white hover:bg-indigo-700'
        }`}
        disabled={isPending}
        onClick={toggle}
      >
        {subscribed ? <BellRing className="h-4 w-4" /> : <BellPlus className="h-4 w-4" />}
        {subscribed ? '구독 중' : '구독하기'}
      </Button>
      {subscriberLabel}
      {errorMessage && <p className="text-center text-xs text-red-600">{errorMessage}</p>}
    </div>
  );
}
