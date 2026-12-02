'use client';

import { useState, useTransition } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { AlertTriangle, ArrowUpRight, Loader2, Trash2 } from 'lucide-react';
import { PATHS } from '@/shared/constants/paths';
import { Button } from '@/shared/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/shared/ui/card';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/shared/ui/dialog';
import { Input } from '@/shared/ui/input';
import { Label } from '@/shared/ui/label';
import { deleteBlogAction } from '../../api/blogs';
import { publishingErrorMessage } from '../../errors';
import { BlogView } from '../../types';

interface BlogDeleteCardProps {
  blog: BlogView;
  totalBlogsCount?: number;
}

/**
 * 회원 계정 탈퇴와 명확히 구분되는 개별 블로그 영구 삭제 카드입니다.
 * 실수로 삭제하지 않도록 모달에서 블로그 슬러그를 정확히 입력했을 때만 삭제 버튼을 활성화합니다.
 */
export default function BlogDeleteCard({ blog, totalBlogsCount = 1 }: BlogDeleteCardProps) {
  const router = useRouter();
  const [open, setOpen] = useState(false);
  const [confirmSlug, setConfirmSlug] = useState('');
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [errorCode, setErrorCode] = useState<string | null>(null);
  const [isPending, startTransition] = useTransition();

  const isMatched = confirmSlug === blog.slug;

  const handleOpenChange = (nextOpen: boolean) => {
    if (isPending) return;
    setOpen(nextOpen);
    if (!nextOpen) {
      setConfirmSlug('');
      setErrorMessage(null);
      setErrorCode(null);
    }
  };

  const handleDelete = (event: React.FormEvent) => {
    event.preventDefault();
    if (!isMatched || isPending) return;

    startTransition(async () => {
      setErrorMessage(null);
      setErrorCode(null);
      const result = await deleteBlogAction(blog.slug);
      if (!result.success) {
        setErrorCode(result.error.code);
        setErrorMessage(publishingErrorMessage(result.error));
        return;
      }
      setOpen(false);
      if (result.data.remainingCount > 0) {
        router.replace('/dashboard/settings');
      } else {
        router.replace(PATHS.COFFEE_CHATS);
      }
      router.refresh();
    });
  };

  return (
    <>
      <Card className="w-full max-w-2xl border-rose-200/90">
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-rose-600">
            <Trash2 className="h-5 w-5" />
            <span>블로그 삭제</span>
          </CardTitle>
          <CardDescription className="break-keep">
            현재 선택된 블로그(<span className="font-semibold text-gray-700">@{blog.slug}</span>)만
            영구 삭제합니다.{' '}
            {totalBlogsCount > 1
              ? '운영 중인 다른 블로그와 회원 계정, 커피챗 대화 기록은 그대로 유지됩니다.'
              : '회원 계정과 로그인 정보, 커피챗 대화 기록은 그대로 유지됩니다.'}
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          <ul className="space-y-1.5 rounded-xl border border-rose-100 bg-rose-50/50 px-4 py-3 text-xs leading-relaxed text-rose-900">
            <li>
              • 작성한 발행 글, 임시저장 글, 카테고리와 구독자 연결이 모두 삭제되며 복구할 수
              없습니다.
            </li>
            <li>
              • 삭제 즉시 <strong className="font-semibold">@{blog.slug}</strong> 주소가 비워져 다른
              회원이 사용할 수 있습니다.
            </li>
            <li>
              • 최대 블로그 개설 한도(3개)에서 1개가 즉시 확보되어 새 블로그를 개설할 수 있습니다.
            </li>
          </ul>

          <div className="flex justify-end">
            <Button
              type="button"
              variant="outline"
              onClick={() => handleOpenChange(true)}
              className="border-rose-200 text-rose-600 hover:bg-rose-50 hover:text-rose-700"
            >
              이 블로그 삭제하기
            </Button>
          </div>
        </CardContent>
      </Card>

      <Dialog open={open} onOpenChange={handleOpenChange}>
        <DialogContent className="sm:max-w-md">
          <DialogHeader>
            <DialogTitle className="flex items-center gap-2 text-rose-600">
              <AlertTriangle className="h-5 w-5 shrink-0" />
              <span>블로그를 영구 삭제하시겠습니까?</span>
            </DialogTitle>
            <DialogDescription className="pt-1 leading-relaxed text-gray-600">
              <strong className="font-semibold text-gray-900">{blog.title}</strong> (
              <span className="font-mono text-xs text-gray-800">@{blog.slug}</span>)의 모든 글과
              카테고리가 즉시 삭제되며 되돌릴 수 없습니다. 회원 계정은 탈퇴되지 않습니다.
            </DialogDescription>
          </DialogHeader>

          <form onSubmit={handleDelete} className="space-y-4">
            <div className="space-y-2">
              <Label htmlFor="confirm-blog-slug" className="text-xs text-gray-700">
                확인을 위해 아래 입력칸에 블로그 주소{' '}
                <code className="rounded bg-gray-100 px-1.5 py-0.5 font-mono text-xs font-bold text-rose-600">
                  {blog.slug}
                </code>
                을(를) 정확히 입력해 주세요.
              </Label>
              <Input
                id="confirm-blog-slug"
                value={confirmSlug}
                onChange={(event) => setConfirmSlug(event.target.value.trim())}
                placeholder={blog.slug}
                autoComplete="off"
                spellCheck={false}
                disabled={isPending}
              />
            </div>

            {errorMessage && (
              <div className="space-y-2 rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-xs text-rose-800">
                <p className="font-medium leading-relaxed">{errorMessage}</p>
                {errorCode === 'ACTIVE_COFFEE_CHAT_EXISTS' && (
                  <Link
                    href={`${PATHS.COFFEE_CHATS}`}
                    onClick={() => setOpen(false)}
                    className="inline-flex items-center gap-1 font-semibold text-rose-700 underline underline-offset-2 hover:text-rose-900"
                  >
                    <span>커피챗 대화함으로 이동하기</span>
                    <ArrowUpRight className="h-3.5 w-3.5" />
                  </Link>
                )}
              </div>
            )}

            <DialogFooter>
              <Button
                type="button"
                variant="outline"
                onClick={() => handleOpenChange(false)}
                disabled={isPending}
              >
                취소
              </Button>
              <Button type="submit" variant="destructive" disabled={!isMatched || isPending}>
                {isPending && <Loader2 className="mr-2 h-4 w-4 animate-spin" />}
                블로그 영구 삭제
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>
    </>
  );
}
