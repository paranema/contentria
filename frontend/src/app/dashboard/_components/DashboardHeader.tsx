'use client';

import { useState, useRef, useEffect, useCallback } from 'react';
import Image from 'next/image';
import Link from 'next/link';
import { SquarePen } from 'lucide-react';
import { Button } from '@/shared/ui/button';
import { useRouter } from 'next/navigation';
import UserAvatar from '@/app/_components/UserAvatar';
import ProfileDropdown from '@/app/_components/ProfileDropdown';
import DashboardMobileNav from './DashboardMobileNav';
import { useMyProfile } from '@/features/member/hooks/useMyProfile';
import { useQueryClient } from '@tanstack/react-query';
import { memberKeys } from '@/features/member/hooks/keys';
import { logoutAction } from '@/features/member/api/auth';
import { BlogView } from '@/features/publishing/types';
import { PATHS } from '@/shared/constants/paths';
import NotificationBell from '@/features/notification/components/NotificationBell';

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
  const queryClient = useQueryClient();
  const router = useRouter();

  const [isProfileOpen, setIsProfileOpen] = useState(false);
  const profileRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (profileRef.current && !profileRef.current.contains(event.target as Node)) {
        setIsProfileOpen(false);
      }
    };

    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  const handleLogout = useCallback(async () => {
    queryClient.setQueryData(memberKeys.profile(), null);
    setIsProfileOpen(false);

    await logoutAction();

    router.refresh();
  }, [queryClient, router]);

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

          <NotificationBell />

          <div className="relative" ref={profileRef}>
            <button
              type="button"
              aria-label="프로필 메뉴 열기"
              onClick={() => setIsProfileOpen((prev) => !prev)}
              className="relative flex h-9 w-9 items-center justify-center overflow-hidden rounded-full border border-gray-200 transition-opacity hover:opacity-90 focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:ring-offset-2"
            >
              <UserAvatar user={user} size={36} />
            </button>

            {isProfileOpen && (
              <ProfileDropdown
                user={user}
                onClose={() => setIsProfileOpen(false)}
                onLogout={handleLogout}
              />
            )}
          </div>
        </div>
      </div>
    </header>
  );
}
