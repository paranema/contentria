'use client';

import LoginPromptDialog from '@/shared/components/LoginPromptDialog';
import { Button } from '@/shared/ui/button';
import { Heart } from 'lucide-react';
import { useState, useTransition } from 'react';
import { likeAction, unlikeAction } from '../api/interactions';
import { interactionErrorMessage } from '../errors';
import { Viewer } from './SubscribeButton';

interface LikeButtonProps {
  postId: string;
  viewer: Viewer;
  initialLiked: boolean;
  initialCount: number;
  /** 로그인 후 돌아올 경로입니다. */
  loginRedirect: string;
}

/** 타인의 게시글에 좋아요를 토글하는 버튼을 렌더링합니다. (interaction 01-rules 흐름 2) */
export default function LikeButton({
  postId,
  viewer,
  initialLiked,
  initialCount,
  loginRedirect,
}: LikeButtonProps) {
  const [liked, setLiked] = useState(initialLiked);
  const [count, setCount] = useState(initialCount);
  const [loginPromptOpen, setLoginPromptOpen] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [isPending, startTransition] = useTransition();

  const content = (
    <>
      <Heart
        className={`h-4 w-4 transition-transform ${
          liked ? 'scale-110 fill-rose-500 text-rose-500' : 'text-gray-500'
        }`}
      />
      <span>좋아요</span>
      <span className="font-semibold tabular-nums">{count.toLocaleString()}</span>
    </>
  );

  if (viewer === 'owner') {
    return (
      <span
        className="inline-flex h-10 items-center gap-2 rounded-full border border-gray-200 bg-gray-50/80 px-4 text-sm font-medium text-gray-600"
        aria-label={`받은 좋아요 ${count.toLocaleString()}개`}
      >
        {content}
      </span>
    );
  }

  if (viewer === 'anonymous') {
    return (
      <>
        <Button
          type="button"
          variant="outline"
          onClick={() => setLoginPromptOpen(true)}
          className="h-10 rounded-full border-gray-200 px-4 text-gray-700 hover:border-rose-200 hover:bg-rose-50/50 hover:text-rose-600"
          aria-label="좋아요"
        >
          {content}
        </Button>

        <LoginPromptDialog
          open={loginPromptOpen}
          onOpenChange={setLoginPromptOpen}
          description="로그인한 회원만 게시글에 좋아요를 남길 수 있습니다. 로그인하시겠습니까?"
          loginRedirect={loginRedirect}
        />
      </>
    );
  }

  const toggle = () =>
    startTransition(async () => {
      setErrorMessage(null);
      const result = liked ? await unlikeAction(postId) : await likeAction(postId);
      if (!result.success) {
        setErrorMessage(interactionErrorMessage(result.error));
        return;
      }
      setCount((previous) => previous + (liked ? -1 : 1));
      setLiked(!liked);
    });

  return (
    <div className="flex flex-col items-center gap-1.5">
      <Button
        type="button"
        variant="outline"
        disabled={isPending}
        onClick={toggle}
        aria-pressed={liked}
        aria-label="좋아요"
        className={`h-10 rounded-full px-4 transition-colors ${
          liked
            ? 'border-rose-200 bg-rose-50/80 text-rose-600 hover:bg-rose-100/70'
            : 'border-gray-200 text-gray-700 hover:border-rose-200 hover:bg-rose-50/40 hover:text-rose-600'
        }`}
      >
        {content}
      </Button>
      {errorMessage && <p className="text-xs text-red-600">{errorMessage}</p>}
    </div>
  );
}
