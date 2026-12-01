'use client';

import { useState } from 'react';
import { Menu } from 'lucide-react';
import { Button } from '@/shared/ui/button';
import {
  Sheet,
  SheetContent,
  SheetDescription,
  SheetHeader,
  SheetTitle,
  SheetTrigger,
} from '@/shared/ui/sheet';
import { MyProfile } from '@/features/member/types';
import AdminNav, { AdminOperatorCard } from './AdminNav';

interface AdminMobileNavProps {
  user: MyProfile;
  blogSlug: string | null;
}

/** 모바일 뷰포트에서 관리자 콘솔 메뉴를 여는 좌측 슬라이드 드로어입니다. */
export default function AdminMobileNav({ user, blogSlug }: AdminMobileNavProps) {
  const [open, setOpen] = useState(false);

  return (
    <Sheet open={open} onOpenChange={setOpen}>
      <SheetTrigger asChild>
        <Button variant="ghost" size="icon" className="mr-1 md:hidden" aria-label="관리 메뉴 열기">
          <Menu className="h-5 w-5" />
        </Button>
      </SheetTrigger>

      <SheetContent side="left" className="w-72 p-0">
        <SheetHeader className="border-b border-gray-100 p-5 text-left">
          <SheetTitle className="sr-only">플랫폼 운영 콘솔</SheetTitle>
          <SheetDescription className="sr-only">플랫폼 관리자 메뉴</SheetDescription>
          <AdminOperatorCard user={user} blogSlug={blogSlug} />
        </SheetHeader>

        <div className="py-2">
          <AdminNav onNavigate={() => setOpen(false)} />
        </div>
      </SheetContent>
    </Sheet>
  );
}
