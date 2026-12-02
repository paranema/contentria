'use client';

import { useState, useTransition } from 'react';
import { useRouter } from 'next/navigation';
import { zodResolver } from '@hookform/resolvers/zod';
import { SubmitHandler, useForm } from 'react-hook-form';
import { AlertTriangle, BookOpen, FolderTree, Loader2 } from 'lucide-react';
import { Alert, AlertDescription, AlertTitle } from '@/shared/ui/alert';
import { Button } from '@/shared/ui/button';
import {
  Card,
  CardContent,
  CardDescription,
  CardFooter,
  CardHeader,
  CardTitle,
} from '@/shared/ui/card';
import { Input } from '@/shared/ui/input';
import { Label } from '@/shared/ui/label';
import { Textarea } from '@/shared/ui/textarea';
import { createBlogAction } from '../../api/blogs';
import { publishingErrorMessage } from '../../errors';
import { CreateBlogFormValues, createBlogSchema } from '../../schemas';
import { MAX_BLOGS_PER_MEMBER } from '../../types';

const SLUG_MAX = 30;
const TITLE_MAX = 50;
const DESCRIPTION_MAX = 300;

interface CreateBlogWelcomeProps {
  existingCount?: number;
}

export default function CreateBlogWelcome({ existingCount = 0 }: CreateBlogWelcomeProps) {
  const {
    register,
    handleSubmit,
    watch,
    formState: { errors },
  } = useForm<CreateBlogFormValues>({
    resolver: zodResolver(createBlogSchema),
    defaultValues: {
      slug: '',
      title: '',
      description: '',
    },
  });

  const router = useRouter();
  const [isPending, startTransition] = useTransition();
  const [error, setError] = useState<string | null>(null);

  const slugValue = watch('slug') ?? '';
  const titleValue = watch('title') ?? '';
  const descriptionValue = watch('description') ?? '';

  const onSubmit: SubmitHandler<CreateBlogFormValues> = (data) => {
    startTransition(async () => {
      setError(null);
      const result = await createBlogAction({
        slug: data.slug.trim(),
        title: data.title.trim(),
        description: data.description.trim() === '' ? null : data.description.trim(),
      });
      if (!result.success) {
        setError(publishingErrorMessage(result.error));
        return;
      }
      router.replace('/dashboard');
      router.refresh();
    });
  };

  return (
    <Card className="w-full max-w-2xl overflow-hidden border-gray-200/80 shadow-sm">
      <CardHeader>
        <CardTitle className="flex items-center gap-2 text-gray-900">
          <BookOpen className="h-5 w-5 text-indigo-600" />
          <span>블로그 기본 정보</span>
        </CardTitle>
        <CardDescription className="break-keep">
          이름과 소개는 개설 후에도 설정에서 언제든 바꿀 수 있습니다.
        </CardDescription>
      </CardHeader>

      <form onSubmit={handleSubmit(onSubmit)}>
        <CardContent className="space-y-5">
          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <Label htmlFor="slug">
                블로그 주소 <span className="text-rose-500">*</span>
              </Label>
              <span className="text-xs tabular-nums text-gray-400">
                {slugValue.length}/{SLUG_MAX}
              </span>
            </div>

            <div
              className={`shadow-xs flex h-10 w-full items-stretch overflow-hidden rounded-md border bg-white transition-[color,box-shadow] focus-within:border-indigo-500 focus-within:ring-2 focus-within:ring-indigo-500/20 ${
                errors.slug
                  ? 'border-red-400 focus-within:border-red-500 focus-within:ring-red-500/20'
                  : 'border-input'
              }`}
            >
              <label
                htmlFor="slug"
                className="flex shrink-0 cursor-text select-none items-center border-r border-gray-200 bg-gray-50 px-3 font-mono text-xs font-medium text-gray-500 sm:text-sm"
              >
                <span className="hidden sm:inline">contentria.com/</span>
                <span>@</span>
              </label>
              <input
                id="slug"
                type="text"
                placeholder="your-blog-name"
                autoFocus
                autoComplete="off"
                spellCheck={false}
                maxLength={SLUG_MAX}
                disabled={isPending}
                aria-invalid={Boolean(errors.slug)}
                aria-describedby={errors.slug ? 'slug-error' : 'slug-help'}
                className="min-w-0 flex-1 bg-transparent px-3 font-mono text-sm text-gray-900 placeholder:font-sans placeholder:text-gray-400 focus:outline-none disabled:cursor-not-allowed disabled:opacity-50"
                {...register('slug', {
                  onChange: (event) => {
                    event.target.value = event.target.value.toLowerCase().replace(/\s+/g, '');
                  },
                })}
              />
            </div>

            {errors.slug ? (
              <p id="slug-error" className="text-xs font-medium text-red-500">
                {errors.slug.message}
              </p>
            ) : (
              <p id="slug-help" className="break-keep text-xs leading-relaxed text-gray-500">
                영문 소문자, 숫자, 하이픈(-) 3~30자로 입력해 주세요. 개설 후에는 블로그 주소를
                변경할 수 없습니다.
              </p>
            )}

            <p className="font-mono text-xs text-gray-500 sm:hidden">
              공개 주소: contentria.com/@{slugValue || 'your-blog-name'}
            </p>
          </div>

          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <Label htmlFor="title">
                블로그 이름 <span className="text-rose-500">*</span>
              </Label>
              <span className="text-xs tabular-nums text-gray-400">
                {titleValue.length}/{TITLE_MAX}
              </span>
            </div>
            <Input
              id="title"
              placeholder="예: 나의 기술과 일상 기록"
              autoComplete="off"
              maxLength={TITLE_MAX}
              disabled={isPending}
              aria-invalid={Boolean(errors.title)}
              aria-describedby={errors.title ? 'title-error' : undefined}
              {...register('title')}
            />
            {errors.title && (
              <p id="title-error" className="text-xs font-medium text-red-500">
                {errors.title.message}
              </p>
            )}
          </div>

          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <Label htmlFor="description">블로그 소개 (선택)</Label>
              <span className="text-xs tabular-nums text-gray-400">
                {descriptionValue.length}/{DESCRIPTION_MAX}
              </span>
            </div>
            <Textarea
              id="description"
              placeholder="블로그에서 다룰 주제나 방문한 독자에게 전할 한두 문장을 적어보세요."
              rows={3}
              maxLength={DESCRIPTION_MAX}
              disabled={isPending}
              aria-invalid={Boolean(errors.description)}
              aria-describedby={errors.description ? 'description-error' : undefined}
              {...register('description')}
            />
            {errors.description && (
              <p id="description-error" className="text-xs font-medium text-red-500">
                {errors.description.message}
              </p>
            )}
          </div>

          <div className="flex items-start gap-2.5 rounded-xl border border-indigo-100 bg-indigo-50/40 px-4 py-3 text-xs leading-relaxed text-gray-600">
            <FolderTree className="mt-0.5 h-4 w-4 shrink-0 text-indigo-600" />
            <p className="break-keep">
              개설 즉시 구성을 바로 확인할 수 있도록 기본 카테고리(
              <strong className="font-semibold text-gray-800">기록 · 독서 · 일상</strong>)와
              임시저장 예시 글 2편이 함께 준비됩니다. 원치 않으면 언제든 수정하거나 삭제할 수
              있습니다.
            </p>
          </div>

          {error && (
            <Alert variant="destructive">
              <AlertTriangle className="h-4 w-4" />
              <AlertTitle>블로그 개설에 실패했습니다</AlertTitle>
              <AlertDescription>{error}</AlertDescription>
            </Alert>
          )}
        </CardContent>

        <CardFooter className="flex flex-wrap items-center justify-between gap-3 border-t bg-gray-50/50 px-6 py-4">
          <span className="text-xs text-gray-500">
            {existingCount > 0
              ? `현재 ${existingCount}/${MAX_BLOGS_PER_MEMBER}개 운영 중 · 최대 ${MAX_BLOGS_PER_MEMBER}개까지 개설 가능`
              : `회원당 최대 ${MAX_BLOGS_PER_MEMBER}개의 블로그를 운영할 수 있습니다.`}
          </span>
          <div className="flex items-center gap-2">
            {existingCount > 0 && (
              <Button
                type="button"
                variant="outline"
                disabled={isPending}
                onClick={() => router.push('/dashboard')}
              >
                취소
              </Button>
            )}
            <Button
              type="submit"
              disabled={isPending}
              className="min-w-[140px] bg-indigo-600 text-white hover:bg-indigo-700"
            >
              {isPending ? (
                <>
                  <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                  개설 중...
                </>
              ) : (
                '블로그 개설하기'
              )}
            </Button>
          </div>
        </CardFooter>
      </form>
    </Card>
  );
}
