'use client';

import Image from 'next/image';
import Link from 'next/link';
import { SquarePen } from 'lucide-react';
import { Button } from '@/shared/ui/button';
import ProfileDropdown from '@/app/_components/ProfileDropdown';
import DashboardMobileNav from './DashboardMobileNav';
import { useMyProfile } from '@/features/member/hooks/useMyProfile';
import { BlogView } from '@/features/publishing/types';
import { PATHS } from '@/shared/constants/paths';
import CoffeeChatHeaderButton from '@/features/coffeechat/components/CoffeeChatHeaderButton';
import NotificationBell from '@/features/notification/components/NotificationBell';
import { loadNotifications } from '@/app/_composition/notifications';

interface DashboardHeaderProps {
  blog: BlogView | null;
  /** (main) 레이아웃에서만 표시하는 모바일 내비게이션 드로어 트리거 여부입니다. */
  showMobileNav?: boolean;
  /** (main) 레이아웃에서만 표시하는 글쓰기 버튼 노출 여부입니다. */
  showWriteButton?: boolean;
}

export default function DashboardHeader({
  blog,
  showMobileNav = false,
  showWriteButton = false,
}: DashboardHeaderProps) {
  const { data: user } = useMyProfile();

  return (
    <header className="sticky top-0 z-30 w-full border-b border-gray-200/80 bg-white/95 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6">
        <div className="flex items-center gap-1.5">
          {showMobileNav && <DashboardMobileNav blog={blog} />}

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
        </div>

        <div className="flex items-center gap-2 sm:gap-3">
          {/* 새 글 작성 버튼을 헤더로 일원화하며, 초안 유실 위험이 있는 에디터와 블로그 생성 전인 온보딩에서는 숨깁니다. */}
          {showWriteButton && (
            <Button asChild size="sm" className="bg-indigo-600 text-white hover:bg-indigo-700">
              <Link href="/dashboard/posts/new">
                <SquarePen className="h-4 w-4" />
                <span className="hidden sm:inline">글쓰기</span>
              </Link>
            </Button>
          )}

          {user && <CoffeeChatHeaderButton currentAccountId={user.accountId} />}

          <NotificationBell loadNotifications={loadNotifications} />

          {user && <ProfileDropdown user={user} blogSlug={blog?.slug ?? null} />}
        </div>
      </div>
    </header>
  );
}
