'use client';

import Link from 'next/link';
import { Coffee, MessageSquare, Settings, Users } from 'lucide-react';
import { PATHS } from '@/shared/constants/paths';
import { Button } from '@/shared/ui/button';
import { Card, CardContent } from '@/shared/ui/card';
import { BlogCoffeeChatSetting, CoffeeChatViewer } from '../types';
import CoffeeChatApplyButton from './CoffeeChatApplyButton';

interface BlogCoffeeChatSidebarCardProps {
  blogSlug: string;
  blogTitle: string;
  hostDisplayName: string;
  viewer: CoffeeChatViewer;
  setting: BlogCoffeeChatSetting | null;
  initialSubscribed: boolean;
  onSubscribeBlog?: (blogSlug: string) => Promise<{ ok: true } | { ok: false; message: string }>;
}

/**
 * 공개 블로그 좌측 사이드바에서 프로필 카드와 카테고리 카드 사이에 배치되는 독립 커피챗 카드입니다.
 * 독자에게는 커피챗이 활성화된 블로그에서만 노출되며, 블로그 소유자 본인에게는 비활성 상태일 때도 설정 바로가기를 안내합니다.
 */
export default function BlogCoffeeChatSidebarCard({
  blogSlug,
  blogTitle,
  hostDisplayName,
  viewer,
  setting,
  initialSubscribed,
  onSubscribeBlog,
}: BlogCoffeeChatSidebarCardProps) {
  const isEnabled = Boolean(setting?.enabled);

  if (viewer !== 'owner' && !isEnabled) {
    return null;
  }

  if (viewer === 'owner') {
    return (
      <Card className={isEnabled ? 'border-indigo-200/80' : 'border-dashed border-gray-200'}>
        <CardContent className="p-4">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-1.5 text-xs font-bold text-gray-900">
              <Coffee className="h-3.5 w-3.5 text-indigo-600" />
              <span>1:1 커피챗</span>
            </div>
            <span
              className={`rounded-full px-2 py-0.5 text-[10px] font-semibold ${
                isEnabled
                  ? 'bg-emerald-50 text-emerald-700 ring-1 ring-inset ring-emerald-200'
                  : 'bg-gray-100 text-gray-500'
              }`}
            >
              {isEnabled ? '운영 중' : '비활성'}
            </span>
          </div>

          {isEnabled ? (
            setting?.intro && (
              <p className="mt-2 line-clamp-3 whitespace-pre-wrap break-keep text-xs leading-relaxed text-gray-600">
                {setting.intro}
              </p>
            )
          ) : (
            <p className="mt-2 break-keep text-xs leading-relaxed text-gray-500">
              설정에서 커피챗을 활성화하면 독자가 대화를 신청할 수 있습니다.
            </p>
          )}

          {isEnabled ? (
            <div className="mt-3.5 grid grid-cols-2 gap-2">
              <Button asChild variant="outline" size="sm" className="w-full text-xs">
                <Link href={PATHS.COFFEE_CHATS}>
                  <MessageSquare className="h-3.5 w-3.5" />
                  <span>대화함</span>
                </Link>
              </Button>
              <Button asChild variant="outline" size="sm" className="w-full text-xs">
                <Link href="/dashboard/settings#coffee-chat">
                  <Settings className="h-3.5 w-3.5" />
                  <span>설정</span>
                </Link>
              </Button>
            </div>
          ) : (
            <Button
              asChild
              variant="outline"
              size="sm"
              className="mt-3.5 w-full border-indigo-200 bg-indigo-50/50 text-xs font-semibold text-indigo-600 hover:bg-indigo-100/60 hover:text-indigo-700"
            >
              <Link href="/dashboard/settings#coffee-chat">
                <Coffee className="h-3.5 w-3.5" />
                <span>커피챗 켜기</span>
              </Link>
            </Button>
          )}
        </CardContent>
      </Card>
    );
  }

  return (
    <Card className="border-indigo-100/90 bg-gradient-to-b from-indigo-50/40 to-white">
      <CardContent className="p-4">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-1.5 text-xs font-bold text-gray-900">
            <Coffee className="h-3.5 w-3.5 text-indigo-600" />
            <span>1:1 커피챗</span>
          </div>
          {setting?.audience === 'SUBSCRIBERS_ONLY' && (
            <span className="inline-flex items-center gap-1 rounded-full bg-indigo-50 px-2 py-0.5 text-[10px] font-semibold text-indigo-600 ring-1 ring-inset ring-indigo-200/70">
              <Users className="h-2.5 w-2.5" />
              <span>구독자 전용</span>
            </span>
          )}
        </div>

        {setting?.intro && (
          <p className="mt-2 line-clamp-3 whitespace-pre-wrap break-keep text-xs leading-relaxed text-gray-600">
            {setting.intro}
          </p>
        )}

        <div className="mt-3.5">
          <CoffeeChatApplyButton
            blogSlug={blogSlug}
            blogTitle={blogTitle}
            hostDisplayName={hostDisplayName}
            viewer={viewer}
            setting={setting}
            initialSubscribed={initialSubscribed}
            onSubscribeBlog={onSubscribeBlog}
            loginRedirect={`/@${blogSlug}`}
            fullWidth
          />
        </div>
      </CardContent>
    </Card>
  );
}
