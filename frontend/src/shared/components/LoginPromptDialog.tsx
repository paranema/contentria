'use client';

import Link from 'next/link';
import { LogIn } from 'lucide-react';
import { PATHS } from '@/shared/constants/paths';
import { Button } from '@/shared/ui/button';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/shared/ui/dialog';

interface LoginPromptDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  title?: string;
  description: string;
  /** 로그인 완료 후 다시 돌아올 경로입니다. */
  loginRedirect: string;
}

/**
 * 비로그인 독자가 회원 전용 기능(구독, 좋아요 등)을 눌렀을 때
 * 즉시 페이지를 이탈시키지 않고 로그인 이동 여부를 먼저 묻는 경량 모달입니다.
 */
export default function LoginPromptDialog({
  open,
  onOpenChange,
  title = '로그인이 필요한 기능입니다',
  description,
  loginRedirect,
}: LoginPromptDialogProps) {
  const loginHref = `${PATHS.LOGIN}?redirect=${encodeURIComponent(loginRedirect)}`;

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-sm">
        <DialogHeader>
          <div className="mb-2 flex h-10 w-10 items-center justify-center rounded-xl bg-indigo-50 text-indigo-600">
            <LogIn className="h-5 w-5" />
          </div>
          <DialogTitle>{title}</DialogTitle>
          <DialogDescription className="break-keep pt-1 leading-relaxed">
            {description}
          </DialogDescription>
        </DialogHeader>

        <DialogFooter className="mt-2">
          <Button type="button" variant="outline" onClick={() => onOpenChange(false)}>
            취소
          </Button>
          <Button asChild className="bg-indigo-600 text-white hover:bg-indigo-700">
            <Link href={loginHref} onClick={() => onOpenChange(false)}>
              로그인하기
            </Link>
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
