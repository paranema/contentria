'use client';

import Image from 'next/image';
import Link from 'next/link';
import { LayoutDashboard } from 'lucide-react';
import { Button } from '@/shared/ui/button';
import ProfileDropdown from '@/app/_components/ProfileDropdown';
import NotificationBell from '@/features/notification/components/NotificationBell';
import { loadNotifications } from '@/app/_composition/notifications';
import { MyProfile } from '@/features/member/types';
import { PATHS } from '@/shared/constants/paths';
import AdminMobileNav from './AdminMobileNav';

interface AdminHeaderProps {
  user: MyProfile;
  blogSlug: string | null;
}

/**
 * 관리자 콘솔 상단 고정 헤더입니다.
 * 블로거 대시보드와 구분되도록 ADMIN 배지를 명시하고, 내 블로그 대시보드 복귀 동선을 함께 제공합니다.
 */
export default function AdminHeader({ user, blogSlug }: AdminHeaderProps) {
  return (
    <header className="sticky top-0 z-30 w-full border-b border-slate-200/90 bg-white/95 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6">
        <div className="flex items-center gap-2">
          <AdminMobileNav user={user} blogSlug={blogSlug} />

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

          <Link
            href={PATHS.ADMIN}
            className="ml-1 inline-flex items-center rounded-md bg-slate-900 px-2 py-0.5 text-[11px] font-bold tracking-wider text-white transition-colors hover:bg-slate-800"
          >
            ADMIN
          </Link>
        </div>

        <div className="flex items-center gap-2 sm:gap-3">
          <Button asChild variant="outline" size="sm" className="border-gray-200 text-gray-700">
            <Link href={PATHS.DASHBOARD}>
              <LayoutDashboard className="h-4 w-4 text-gray-500" />
              <span className="hidden sm:inline">내 블로그 대시보드</span>
            </Link>
          </Button>

          <NotificationBell loadNotifications={loadNotifications} />

          <ProfileDropdown user={user} blogSlug={blogSlug} />
        </div>
      </div>
    </header>
  );
}
