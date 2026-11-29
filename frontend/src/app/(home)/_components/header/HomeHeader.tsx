'use client';

import Link from 'next/link';
import Image from 'next/image';
import { useState, useEffect, useRef, useCallback } from 'react';
import { useRouter } from 'next/navigation';
import { useQueryClient } from '@tanstack/react-query';
import { SquarePen } from 'lucide-react';

import ProfileDropdown from '@/app/_components/ProfileDropdown';
import UserAvatar from '@/app/_components/UserAvatar';
import NotificationBell from '@/features/notification/components/NotificationBell';
import { PATHS } from '@/shared/constants/paths';
import { Button } from '@/shared/ui/button';
import { useMyProfile } from '@/features/member/hooks/useMyProfile';
import { memberKeys } from '@/features/member/hooks/keys';
import { logoutAction } from '@/features/member/api/auth';

export default function HomeHeader() {
  const { data: user } = useMyProfile();

  const queryClient = useQueryClient();
  const router = useRouter();

  const [isDropdownOpen, setIsDropdownOpen] = useState(false);
  const dropdownRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (dropdownRef.current && !dropdownRef.current.contains(event.target as Node)) {
        setIsDropdownOpen(false);
      }
    };
    document.addEventListener('mousedown', handleClickOutside);
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
    };
  }, []);

  const handleLogout = useCallback(async () => {
    queryClient.setQueryData(memberKeys.profile(), null);
    setIsDropdownOpen(false);

    await logoutAction();

    router.refresh();
  }, [queryClient, router]);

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

              <NotificationBell />

              <div ref={dropdownRef} className="relative">
                <button
                  type="button"
                  aria-label="프로필 메뉴 열기"
                  className="relative flex h-9 w-9 items-center justify-center overflow-hidden rounded-full border border-gray-200 transition-opacity hover:opacity-90 focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:ring-offset-2"
                  onClick={() => setIsDropdownOpen((prev) => !prev)}
                >
                  <UserAvatar user={user} size={36} />
                </button>
                {isDropdownOpen && (
                  <ProfileDropdown
                    user={user}
                    onClose={() => setIsDropdownOpen(false)}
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
