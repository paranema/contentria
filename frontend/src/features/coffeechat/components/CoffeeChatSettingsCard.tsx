'use client';

import { useState, useTransition } from 'react';
import { useRouter } from 'next/navigation';
import { Coffee, Loader2, Users } from 'lucide-react';
import { Button } from '@/shared/ui/button';
import {
  Card,
  CardContent,
  CardDescription,
  CardFooter,
  CardHeader,
  CardTitle,
} from '@/shared/ui/card';
import { Label } from '@/shared/ui/label';
import { Textarea } from '@/shared/ui/textarea';
import { updateBlogCoffeeChatSettingAction } from '../api/coffeeChat';
import { coffeeChatErrorMessage } from '../errors';
import { BlogCoffeeChatSetting, CoffeeChatAudience } from '../types';

interface CoffeeChatSettingsCardProps {
  blogSlug: string;
  initialSetting: BlogCoffeeChatSetting | null;
}

const INTRO_MAX = 500;

export default function CoffeeChatSettingsCard({
  blogSlug,
  initialSetting,
}: CoffeeChatSettingsCardProps) {
  const router = useRouter();
  const [isPending, startTransition] = useTransition();

  const [saved, setSaved] = useState({
    enabled: initialSetting?.enabled ?? false,
    audience: (initialSetting?.audience ?? 'ANYONE') as CoffeeChatAudience,
    intro: initialSetting?.intro ?? '',
  });
  const [enabled, setEnabled] = useState(saved.enabled);
  const [audience, setAudience] = useState<CoffeeChatAudience>(saved.audience);
  const [intro, setIntro] = useState(saved.intro);

  const isDirty = enabled !== saved.enabled || audience !== saved.audience || intro !== saved.intro;

  const handleSave = (event: React.FormEvent) => {
    event.preventDefault();
    startTransition(async () => {
      const normalizedIntro = intro.trim() === '' ? null : intro.trim();
      const result = await updateBlogCoffeeChatSettingAction(blogSlug, {
        enabled,
        audience,
        intro: normalizedIntro,
      });
      if (!result.success) {
        alert(coffeeChatErrorMessage(result.error));
        return;
      }
      const next = {
        enabled: result.data.enabled,
        audience: result.data.audience,
        intro: result.data.intro ?? '',
      };
      setSaved(next);
      setEnabled(next.enabled);
      setAudience(next.audience);
      setIntro(next.intro);
      alert('커피챗 설정이 저장되었습니다.');
      router.refresh();
    });
  };

  return (
    <Card id="coffee-chat" className="w-full max-w-2xl scroll-mt-24">
      <CardHeader>
        <div className="flex items-center justify-between gap-4">
          <div className="space-y-1">
            <CardTitle className="flex items-center gap-2">
              <Coffee className="h-5 w-5 text-indigo-600" />
              <span>커피챗 설정</span>
            </CardTitle>
            <CardDescription>
              독자가 내 블로그와 게시글을 읽고 1:1 커피챗 대화를 신청할 수 있도록 허용합니다. 실시간
              접속 없이도 편한 시간에 주고받을 수 있습니다.
            </CardDescription>
          </div>
          <button
            type="button"
            role="switch"
            aria-checked={enabled}
            aria-label="커피챗 받기 활성화"
            disabled={isPending}
            onClick={() => setEnabled((prev) => !prev)}
            className={`relative inline-flex h-6 w-11 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500 focus-visible:ring-offset-2 ${
              enabled ? 'bg-indigo-600' : 'bg-gray-200'
            }`}
          >
            <span
              className={`pointer-events-none inline-block h-5 w-5 transform rounded-full bg-white shadow ring-0 transition duration-200 ease-in-out ${
                enabled ? 'translate-x-5' : 'translate-x-0'
              }`}
            />
          </button>
        </div>
      </CardHeader>

      <form onSubmit={handleSave}>
        <CardContent className="space-y-5">
          <div className="space-y-2.5">
            <Label>신청 가능 대상</Label>
            <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
              <button
                type="button"
                disabled={!enabled || isPending}
                onClick={() => setAudience('ANYONE')}
                className={`flex flex-col items-start rounded-xl border p-3.5 text-left transition-all ${
                  audience === 'ANYONE'
                    ? 'border-indigo-500 bg-indigo-50/50 ring-1 ring-indigo-500'
                    : 'border-gray-200 bg-white hover:border-gray-300'
                } ${!enabled ? 'cursor-not-allowed opacity-55' : ''}`}
              >
                <span className="text-sm font-semibold text-gray-900">로그인한 회원 누구나</span>
                <span className="mt-1 text-xs text-gray-500">
                  관심 있는 독자라면 별도 제약 없이 신청할 수 있습니다.
                </span>
              </button>

              <button
                type="button"
                disabled={!enabled || isPending}
                onClick={() => setAudience('SUBSCRIBERS_ONLY')}
                className={`flex flex-col items-start rounded-xl border p-3.5 text-left transition-all ${
                  audience === 'SUBSCRIBERS_ONLY'
                    ? 'border-indigo-500 bg-indigo-50/50 ring-1 ring-indigo-500'
                    : 'border-gray-200 bg-white hover:border-gray-300'
                } ${!enabled ? 'cursor-not-allowed opacity-55' : ''}`}
              >
                <span className="inline-flex items-center gap-1.5 text-sm font-semibold text-gray-900">
                  <Users className="h-3.5 w-3.5 text-indigo-600" />
                  <span>블로그 구독자만</span>
                </span>
                <span className="mt-1 text-xs text-gray-500">
                  내 블로그를 구독 중인 독자에게만 신청 자격을 부여합니다.
                </span>
              </button>
            </div>
          </div>

          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <Label htmlFor="coffee-chat-intro">커피챗 소개 및 환영 주제 (선택)</Label>
              <span className="text-xs tabular-nums text-gray-400">
                {intro.length}/{INTRO_MAX}
              </span>
            </div>
            <Textarea
              id="coffee-chat-intro"
              value={intro}
              onChange={(e) => setIntro(e.target.value.slice(0, INTRO_MAX))}
              disabled={!enabled || isPending}
              rows={3}
              placeholder="예: 백엔드 커리어 전환, 사이드 프로젝트, 아키텍처 고민 등 편하게 질문 남겨주세요!"
            />
            <p className="text-xs text-gray-500">
              신청 모달과 게시글 작성자 소개 영역에 함께 표시되어 독자가 대화 주제를 잡는 데 도움을
              줍니다.
            </p>
          </div>
        </CardContent>

        <CardFooter className="flex justify-end border-t bg-gray-50/50 px-6 py-4">
          <Button type="submit" disabled={!isDirty || isPending} className="min-w-[100px]">
            {isPending ? (
              <>
                <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                저장 중...
              </>
            ) : (
              '저장하기'
            )}
          </Button>
        </CardFooter>
      </form>
    </Card>
  );
}
