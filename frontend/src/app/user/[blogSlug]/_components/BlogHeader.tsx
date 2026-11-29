'use client';

import { useState, useRef, useEffect, useCallback } from 'react';
import Link from 'next/link';
import Image from 'next/image';
import { useRouter } from 'next/navigation';
import { SquarePen } from 'lucide-react';

import ProfileDropdown from '@/app/_components/ProfileDropdown';
import UserAvatar from '@/app/_components/UserAvatar';
import NotificationBell from '@/features/notification/components/NotificationBell';
import { Button } from '@/shared/ui/button';
import { PATHS } from '@/shared/constants/paths';
import { logoutAction } from '@/features/member/api/auth';
import { useMyProfile } from '@/features/member/hooks/useMyProfile';
import { useQueryClient } from '@tanstack/react-query';
import { memberKeys } from '@/features/member/hooks/keys';

interface BlogHeaderProps {
  blogSlug: string;
}

export default function BlogHeader({ blogSlug }: BlogHeaderProps) {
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
      <div className="mx-auto flex h-16 max-w-[1440px] items-center justify-between px-4 sm:px-6">
        <div className="flex min-w-0 items-center gap-2.5">
          <Link href={PATHS.HOME} className="flex shrink-0 items-center gap-2">
            <Image
              src="/contentria-icon.png"
              alt="Contentria 로고"
              width={28}
              height={28}
              priority
              className="h-7 w-7 object-contain"
            />
            <span className="text-lg font-bold tracking-tight text-gray-900 sm:text-xl">
              Contentria
            </span>
          </Link>

          <span className="text-gray-300">/</span>

          <Link
            href={`/@${blogSlug}`}
            className="truncate text-sm font-semibold text-gray-600 transition-colors hover:text-indigo-600"
          >
            @{blogSlug}
          </Link>
        </div>

        <div className="flex shrink-0 items-center gap-2 sm:gap-3">
          {user ? (
            <>
              <Button asChild size="sm" className="bg-indigo-600 text-white hover:bg-indigo-700">
                <Link href="/dashboard/posts/new">
                  <SquarePen className="h-4 w-4" />
                  <span className="hidden sm:inline">글쓰기</span>
                </Link>
              </Button>

              <NotificationBell />

              <div className="relative" ref={profileRef}>
                <button
                  type="button"
                  onClick={() => setIsProfileOpen((prev) => !prev)}
                  className="relative flex h-9 w-9 items-center justify-center overflow-hidden rounded-full border border-gray-200 transition-opacity hover:opacity-90 focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:ring-offset-2"
                  aria-label="프로필 메뉴 열기"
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
