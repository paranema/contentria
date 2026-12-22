'use client';

import Link from 'next/link';
import Image from 'next/image';
import { usePathname } from 'next/navigation';

import HeaderWriteButton from '@/app/_components/HeaderWriteButton';
import ProfileDropdown from '@/app/_components/ProfileDropdown';
import CoffeeChatHeaderButton from '@/features/coffeechat/components/CoffeeChatHeaderButton';
import NotificationBell from '@/features/notification/components/NotificationBell';
import { loadNotifications } from '@/app/_composition/notifications';
import { PATHS } from '@/shared/constants/paths';
import { useMyProfile } from '@/features/member/hooks/useMyProfile';

export default function HomeHeader() {
  const { data: user } = useMyProfile();
  const pathname = usePathname();
  const isTrends = pathname?.startsWith(PATHS.TRENDS) ?? false;

  return (
    <header className="sticky top-0 z-40 border-b border-gray-200/80 bg-white/95 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-6">
        <div className="flex items-center gap-4 sm:gap-6">
          <Link href={PATHS.HOME} className="flex items-center gap-2.5">
            <Image
              src="/contentria-icon.png"
              alt=""
              width={28}
              height={28}
              priority
              className="h-7 w-7 object-contain"
            />
            <span className="text-xl font-bold tracking-tight text-gray-900">Contentria</span>
          </Link>

          <nav aria-label="주요 서비스" className="flex items-center gap-1">
            <Link
              href={PATHS.HOME}
              className={`rounded-lg px-2.5 py-1.5 text-sm font-semibold transition-colors sm:px-3 ${
                !isTrends
                  ? 'bg-indigo-50 text-indigo-700'
                  : 'text-gray-600 hover:bg-gray-100 hover:text-gray-900'
              }`}
            >
              블로그
            </Link>
            <Link
              href={PATHS.TRENDS}
              className={`rounded-lg px-2.5 py-1.5 text-sm font-semibold transition-colors sm:px-3 ${
                isTrends
                  ? 'bg-indigo-50 text-indigo-700'
                  : 'text-gray-600 hover:bg-gray-100 hover:text-gray-900'
              }`}
            >
              GitHub 트렌드
            </Link>
          </nav>
        </div>

        <div className="flex items-center gap-2 sm:gap-3">
          {user ? (
            <>
              <HeaderWriteButton />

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
