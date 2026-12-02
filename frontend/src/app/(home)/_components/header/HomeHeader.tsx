'use client';

import Link from 'next/link';
import Image from 'next/image';
import { SquarePen } from 'lucide-react';

import ProfileDropdown from '@/app/_components/ProfileDropdown';
import CoffeeChatHeaderButton from '@/features/coffeechat/components/CoffeeChatHeaderButton';
import NotificationBell from '@/features/notification/components/NotificationBell';
import { loadNotifications } from '@/app/_composition/notifications';
import { PATHS } from '@/shared/constants/paths';
import { Button } from '@/shared/ui/button';
import { useMyProfile } from '@/features/member/hooks/useMyProfile';

export default function HomeHeader() {
  const { data: user } = useMyProfile();

  return (
    <header className="sticky top-0 z-30 border-b border-gray-200/80 bg-white/95 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-6">
        <Link href={PATHS.HOME} className="flex items-center gap-2.5">
          <Image
            src="/contentria-icon.png"
            alt="Contentria 로고"
            width={28}
            height={28}
            priority
            className="h-7 w-7 object-contain"
          />
          <span className="text-xl font-bold tracking-tight text-gray-900">Contentria</span>
        </Link>

        <div className="flex items-center gap-2 sm:gap-3">
          {user ? (
            <>
              <Button asChild size="sm" className="bg-indigo-600 text-white hover:bg-indigo-700">
                <Link href="/dashboard/posts/new">
                  <SquarePen className="h-4 w-4" />
                  <span className="hidden sm:inline">글쓰기</span>
                </Link>
              </Button>

              <CoffeeChatHeaderButton currentAccountId={user.accountId} />

              <NotificationBell loadNotifications={loadNotifications} />

              <ProfileDropdown user={user} />
            </>
          ) : (
            <>
              <Link
                href={PATHS.LOGIN}
                className="rounded-lg px-3 py-2 text-sm font-medium text-gray-600 transition-colors hover:bg-gray-100 hover:text-gray-900"
              >
                로그인
              </Link>
              <Link
                href={PATHS.SIGNUP}
                className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white shadow-sm transition-colors hover:bg-indigo-700"
              >
                시작하기
              </Link>
            </>
          )}
        </div>
      </div>
    </header>
  );
}
