'use client';

import { useState, useTransition } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { BellPlus, Coffee, ExternalLink, FileText, Loader2, MessageSquareText } from 'lucide-react';
import LoginPromptDialog from '@/shared/components/LoginPromptDialog';
import { PATHS } from '@/shared/constants/paths';
import { Button } from '@/shared/ui/button';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/shared/ui/dialog';
import { Label } from '@/shared/ui/label';
import { Textarea } from '@/shared/ui/textarea';
import { requestCoffeeChatAction } from '../api/coffeeChat';
import { coffeeChatErrorMessage } from '../errors';
import { BlogCoffeeChatSetting, CoffeeChatViewer } from '../types';

interface CoffeeChatApplyButtonProps {
  blogSlug: string;
  blogTitle: string;
  hostDisplayName: string;
  viewer: CoffeeChatViewer;
  setting: BlogCoffeeChatSetting | null;
  initialSubscribed: boolean;
  onSubscribeBlog?: (blogSlug: string) => Promise<{ ok: true } | { ok: false; message: string }>;
  originPost?: {
    postId: string;
    title: string;
    slug: string;
  } | null;
  loginRedirect?: string;
  fullWidth?: boolean;
}

const MIN_LENGTH = 10;
const MAX_LENGTH = 1000;

export default function CoffeeChatApplyButton({
  blogSlug,
  blogTitle,
  hostDisplayName,
  viewer,
  setting,
  initialSubscribed,
  onSubscribeBlog,
  originPost = null,
  loginRedirect,
  fullWidth = false,
}: CoffeeChatApplyButtonProps) {
  const router = useRouter();
  const [open, setOpen] = useState(false);
  const [loginPromptOpen, setLoginPromptOpen] = useState(false);
  const [subscribed, setSubscribed] = useState(initialSubscribed);
  const [message, setMessage] = useState('');
  const [errorText, setErrorText] = useState<string | null>(null);
  const [existingSessionId, setExistingSessionId] = useState<string | null>(
    setting?.openSessionId ?? null
  );
  const [isPending, startTransition] = useTransition();

  if (!setting?.enabled || viewer === 'owner') {
    return null;
  }

  const redirectPath = loginRedirect ?? `/@${blogSlug}`;
  const needsSubscription = setting.audience === 'SUBSCRIBERS_ONLY' && !subscribed;
  const trimmedLength = message.trim().length;

  if (existingSessionId) {
    return (
      <Button
        asChild
        variant="outline"
        size="sm"
        className={`${fullWidth ? 'w-full' : ''} border-indigo-200 bg-indigo-50/70 font-semibold text-indigo-700 hover:bg-indigo-100/70 hover:text-indigo-800`}
      >
        <Link href={`${PATHS.COFFEE_CHATS}?session=${encodeURIComponent(existingSessionId)}`}>
          <MessageSquareText className="h-4 w-4" />
          <span>진행 중인 커피챗</span>
        </Link>
      </Button>
    );
  }

  const handleOpenClick = () => {
    if (viewer === 'anonymous') {
      setLoginPromptOpen(true);
      return;
    }
    setErrorText(null);
    setOpen(true);
  };

  const handleSubscribeAndUnlock = () => {
    if (!onSubscribeBlog) return;
    setErrorText(null);
    startTransition(async () => {
      const result = await onSubscribeBlog(blogSlug);
      if (!result.ok) {
        setErrorText(result.message);
        return;
      }
      setSubscribed(true);
      router.refresh();
    });
  };

  const handleSubmit = (event: React.FormEvent) => {
    event.preventDefault();
    if (trimmedLength < MIN_LENGTH || trimmedLength > MAX_LENGTH) {
      setErrorText('신청 메시지는 공백 제외 10자 이상 1,000자 이하로 입력해주세요.');
      return;
    }
    setErrorText(null);
    startTransition(async () => {
      const result = await requestCoffeeChatAction(blogSlug, {
        originPostId: originPost?.postId ?? null,
        applicationMessage: message.trim(),
      });
      if (!result.success) {
        if (result.error.code === 'DUPLICATE_OPEN_SESSION' && result.error.existingSessionId) {
          setExistingSessionId(result.error.existingSessionId);
        }
        if (result.error.code === 'SUBSCRIPTION_REQUIRED') {
          setSubscribed(false);
        }
        setErrorText(coffeeChatErrorMessage(result.error));
        return;
      }
      setOpen(false);
      router.push(`${PATHS.COFFEE_CHATS}?session=${encodeURIComponent(result.data.sessionId)}`);
    });
  };

  return (
    <>
      <Button
        type="button"
        variant="outline"
        size="sm"
        onClick={handleOpenClick}
        className={`${fullWidth ? 'w-full' : ''} rounded-full border-indigo-200 bg-white px-4 font-semibold text-indigo-600 shadow-sm transition-colors hover:border-indigo-300 hover:bg-indigo-50/70 hover:text-indigo-700`}
      >
        <Coffee className="h-4 w-4" />
        <span>커피챗 신청</span>
      </Button>

      <LoginPromptDialog
        open={loginPromptOpen}
        onOpenChange={setLoginPromptOpen}
        description={`${hostDisplayName}님에게 1:1 커피챗을 신청하려면 먼저 로그인해주세요.`}
        loginRedirect={redirectPath}
      />

      <Dialog open={open} onOpenChange={setOpen}>
        <DialogContent className="max-w-lg">
          <DialogHeader>
            <div className="mb-1 flex items-center gap-2 text-indigo-600">
              <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-indigo-50">
                <Coffee className="h-5 w-5" />
              </div>
              <span className="text-xs font-semibold tracking-wide">1:1 커피챗</span>
            </div>
            <DialogTitle>{hostDisplayName}님에게 커피챗 신청</DialogTitle>
            <DialogDescription className="break-keep">
              {blogTitle} (@{blogSlug}) 블로거가 수락하면 1:1 채팅방이 열립니다.
            </DialogDescription>
          </DialogHeader>

          <div className="space-y-4">
            {setting.intro && (
              <div className="rounded-xl border border-indigo-100 bg-indigo-50/50 px-4 py-3 text-sm leading-relaxed text-slate-700">
                <p className="mb-1 text-xs font-semibold text-indigo-600">블로거의 안내</p>
                <p className="whitespace-pre-wrap break-keep">{setting.intro}</p>
              </div>
            )}

            {originPost && (
              <div className="flex items-center gap-2.5 rounded-xl border border-gray-200/80 bg-gray-50 px-3.5 py-2.5 text-xs text-gray-600">
                <FileText className="h-4 w-4 shrink-0 text-gray-400" />
                <span className="truncate">
                  함께 전달되는 읽은 글:{' '}
                  <strong className="font-semibold text-gray-900">{originPost.title}</strong>
                </span>
              </div>
            )}

            {needsSubscription ? (
              <div className="rounded-xl border border-amber-200 bg-amber-50/70 p-4 text-sm text-amber-950">
                <p className="font-semibold">구독자 전용 커피챗입니다</p>
                <p className="mt-1 break-keep text-xs leading-relaxed text-amber-800">
                  이 블로그는 구독 중인 독자에게만 커피챗 신청을 받고 있습니다. 지금 무료로 구독하고
                  바로 신청서를 작성해보세요.
                </p>
                <Button
                  type="button"
                  size="sm"
                  disabled={isPending}
                  onClick={handleSubscribeAndUnlock}
                  className="mt-3 bg-indigo-600 text-white hover:bg-indigo-700"
                >
                  {isPending ? (
                    <Loader2 className="h-4 w-4 animate-spin" />
                  ) : (
                    <BellPlus className="h-4 w-4" />
                  )}
                  <span>블로그 구독하고 바로 신청하기</span>
                </Button>
              </div>
            ) : (
              <form id="coffee-chat-apply-form" onSubmit={handleSubmit} className="space-y-3">
                <div className="space-y-2">
                  <div className="flex items-center justify-between">
                    <Label htmlFor="coffee-chat-message">인사말 및 궁금한 내용</Label>
                    <span className="text-xs tabular-nums text-gray-400">
                      {trimmedLength}/{MAX_LENGTH}
                    </span>
                  </div>
                  <Textarea
                    id="coffee-chat-message"
                    value={message}
                    onChange={(e) => setMessage(e.target.value.slice(0, MAX_LENGTH))}
                    disabled={isPending}
                    rows={5}
                    placeholder="간단한 자기소개와 함께 어떤 주제로 이야기를 나누고 싶은지 구체적으로 남겨주시면 수락 확률이 높아집니다. (최소 10자)"
                  />
                </div>
              </form>
            )}

            {errorText && (
              <div className="rounded-lg bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-600">
                <p>{errorText}</p>
                {existingSessionId && (
                  <Link
                    href={`${PATHS.COFFEE_CHATS}?session=${encodeURIComponent(existingSessionId)}`}
                    className="mt-1.5 inline-flex items-center gap-1 font-semibold text-indigo-600 underline"
                  >
                    열려 있는 대화방으로 이동하기
                    <ExternalLink className="h-3 w-3" />
                  </Link>
                )}
              </div>
            )}
          </div>

          <DialogFooter className="mt-2">
            <Button
              type="button"
              variant="outline"
              disabled={isPending}
              onClick={() => setOpen(false)}
            >
              닫기
            </Button>
            {!needsSubscription && (
              <Button
                type="submit"
                form="coffee-chat-apply-form"
                disabled={isPending || trimmedLength < MIN_LENGTH}
                className="bg-indigo-600 text-white hover:bg-indigo-700"
              >
                {isPending ? (
                  <>
                    <Loader2 className="h-4 w-4 animate-spin" />
                    <span>신청 중...</span>
                  </>
                ) : (
                  <span>커피챗 신청 보내기</span>
                )}
              </Button>
            )}
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </>
  );
}
