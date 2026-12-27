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
  const isNews = pathname?.startsWith(PATHS.NEWS) ?? false;
  const isBriefing = pathname?.startsWith(PATHS.BRIEFING) ?? false;
  const isBills = pathname?.startsWith(PATHS.BILLS) ?? false;
  const isJobs = pathname?.startsWith(PATHS.JOBS) ?? false;

  const navItems = [
    {
      href: PATHS.HOME,
      label: '홈',
      active: !isTrends && !isNews && !isBriefing && !isBills && !isJobs,
    },
    { href: PATHS.TRENDS, label: 'GitHub 트렌드', active: isTrends },
    { href: PATHS.NEWS, label: '개발 뉴스', active: isNews },
    { href: PATHS.BRIEFING, label: '정책 브리핑', active: isBriefing },
    { href: PATHS.BILLS, label: '국회 법안', active: isBills },
    { href: PATHS.JOBS, label: '채용', active: isJobs },
  ];

  return (
    <header className="sticky top-0 z-40 border-b border-gray-200/80 bg-white/95 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between gap-3 px-4 sm:px-6">
        <div className="flex min-w-0 items-center gap-6">
          <Link href={PATHS.HOME} className="flex shrink-0 items-center gap-2.5">
            <Image
              src="/contentria-icon.png"
              alt=""
              width={28}
              height={28}
              priority
              className="h-7 w-7 object-contain"
            />
            <span className="whitespace-nowrap text-xl font-bold tracking-tight text-gray-900">
              Contentria
            </span>
          </Link>

          <nav aria-label="주요 서비스" className="hidden items-center gap-1 sm:flex">
            {navItems.map((item) => (
              <Link
                key={item.href}
                href={item.href}
                aria-current={item.active ? 'page' : undefined}
                className={`relative flex h-16 shrink-0 items-center whitespace-nowrap px-3 text-sm font-semibold transition-colors ${
                  item.active
                    ? 'text-indigo-600 after:absolute after:inset-x-2 after:bottom-0 after:h-0.5 after:rounded-full after:bg-indigo-600'
                    : 'text-gray-600 hover:text-gray-900'
                }`}
              >
                {item.label}
              </Link>
            ))}
          </nav>
        </div>

        <div className="flex shrink-0 items-center gap-2 sm:gap-3">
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
                className="whitespace-nowrap rounded-lg px-3 py-2 text-sm font-medium text-gray-600 transition-colors hover:bg-gray-100 hover:text-gray-900"
              >
                로그인
              </Link>
              <Link
                href={PATHS.SIGNUP}
                className="whitespace-nowrap rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white shadow-sm transition-colors hover:bg-indigo-700"
              >
                시작하기
              </Link>
            </>
          )}
        </div>
      </div>

      {/* 모바일에서는 상단 바 혼잡과 세로 줄바꿈을 막기 위해 2단 네비게이션으로 분리합니다. */}
      <nav
        aria-label="주요 서비스 모바일"
        className="overflow-x-auto border-t border-gray-100 bg-white/95 px-2.5 sm:hidden"
      >
        <div className="flex items-center gap-0.5">
          {navItems.map((item) => (
            <Link
              key={item.href}
              href={item.href}
              aria-current={item.active ? 'page' : undefined}
              className={`relative shrink-0 whitespace-nowrap px-2.5 py-2 text-[13px] font-semibold transition-colors ${
                item.active
                  ? 'text-indigo-600 after:absolute after:inset-x-2 after:bottom-0 after:h-0.5 after:rounded-full after:bg-indigo-600'
                  : 'text-gray-600 hover:text-gray-900'
              }`}
            >
              {item.label}
            </Link>
          ))}
        </div>
      </nav>
    </header>
  );
}
