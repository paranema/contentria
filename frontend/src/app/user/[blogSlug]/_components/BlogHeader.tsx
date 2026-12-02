'use client';

import Link from 'next/link';
import Image from 'next/image';
import { usePathname } from 'next/navigation';
import { SquarePen } from 'lucide-react';

import ProfileDropdown from '@/app/_components/ProfileDropdown';
import CoffeeChatHeaderButton from '@/features/coffeechat/components/CoffeeChatHeaderButton';
import NotificationBell from '@/features/notification/components/NotificationBell';
import { loadNotifications } from '@/app/_composition/notifications';
import { Button } from '@/shared/ui/button';
import { PATHS } from '@/shared/constants/paths';
import { withRedirectQuery } from '@/shared/lib/authRedirect';
import { useMyProfile } from '@/features/member/hooks/useMyProfile';

interface BlogHeaderProps {
  blogSlug: string;
}

/** 내부 rewrite 경로(`/user/slug/posts/post`)와 공개 경로(`/@slug/post`)를 공개 URL로 정규화합니다. */
function canonicalPublicPath(pathname: string | null, blogSlug: string): string {
  if (!pathname) return `/@${blogSlug}`;
  if (pathname.startsWith('/@')) return pathname;
  const postMatch = /^\/user\/([^/]+)\/posts\/([^/]+)$/.exec(pathname);
  if (postMatch) return `/@${postMatch[1]}/${postMatch[2]}`;
  const blogMatch = /^\/user\/([^/]+)$/.exec(pathname);
  if (blogMatch) return `/@${blogMatch[1]}`;
  return `/@${blogSlug}`;
}

export default function BlogHeader({ blogSlug }: BlogHeaderProps) {
  const { data: user } = useMyProfile();
  const pathname = usePathname();
  const currentPath = canonicalPublicPath(pathname, blogSlug);

  return (
    <header className="sticky top-0 z-30 w-full border-b border-gray-200/80 bg-white/95 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4 sm:px-6">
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

              <CoffeeChatHeaderButton currentAccountId={user.accountId} />

              <NotificationBell loadNotifications={loadNotifications} />

              <ProfileDropdown user={user} />
            </>
          ) : (
            <>
              <Link
                href={withRedirectQuery(PATHS.LOGIN, currentPath)}
                className="rounded-lg px-3 py-2 text-sm font-medium text-gray-600 transition-colors hover:bg-gray-100 hover:text-gray-900"
              >
                로그인
              </Link>
              <Link
                href={withRedirectQuery(PATHS.SIGNUP, currentPath)}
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
