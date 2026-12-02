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
import { BlogView } from '@/features/publishing/types';
import DashboardNav from './DashboardNav';
import DashboardProfileCard from './DashboardProfileCard';

interface DashboardMobileNavProps {
  blogs: BlogView[];
  blog: BlogView | null;
}

/**
 * 모바일용 대시보드 내비게이션 드로어입니다.
 * 고정 오버레이 버튼 대신 헤더 좌측 영역에 트리거를 배치해 로고 가림을 방지하며, 메뉴 이동 시 드로어를 닫습니다.
 */
export default function DashboardMobileNav({ blogs, blog }: DashboardMobileNavProps) {
  const [open, setOpen] = useState(false);

  return (
    <Sheet open={open} onOpenChange={setOpen}>
      <SheetTrigger asChild>
        <Button variant="ghost" size="icon" className="mr-1 md:hidden" aria-label="메뉴 열기">
          <Menu className="h-5 w-5" />
        </Button>
      </SheetTrigger>

      <SheetContent side="left" className="w-72 p-0">
        <SheetHeader className="border-b border-gray-100 p-5 text-left">
          <SheetTitle className="sr-only">블로그 관리</SheetTitle>
          <SheetDescription className="sr-only">대시보드 관리 메뉴</SheetDescription>
          <DashboardProfileCard blog={blog} />
        </SheetHeader>

        <div className="py-2">
          <DashboardNav blogs={blogs} activeBlog={blog} onNavigate={() => setOpen(false)} />
        </div>
      </SheetContent>
    </Sheet>
  );
}
