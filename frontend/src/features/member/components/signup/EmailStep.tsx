'use client';

import GoogleLoginButton from '../GoogleLoginButton';
import Link from 'next/link';
import { SubmitHandler, useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { PATHS } from '@/shared/constants/paths';
import { withRedirectQuery } from '@/shared/lib/authRedirect';
import { memberErrorMessage } from '../../errors';
import { EmailStepFormData, emailStepSchema } from '../../schemas';
import { useSignUpFlow } from '../../hooks/useSignUpFlow';
import { Label } from '@/shared/ui/label';
import { Input } from '@/shared/ui/input';
import { Button } from '@/shared/ui/button';
import { Loader2 } from 'lucide-react';
import { Separator } from '@/shared/ui/separator';

export default function EmailStep({ redirectTo = null }: { redirectTo?: string | null }) {
  const { email, isLoading, error, submitEmail, startGoogleLogin } = useSignUpFlow();
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<EmailStepFormData>({
    resolver: zodResolver(emailStepSchema),
    mode: 'onBlur',
    defaultValues: { email },
  });

  const onSubmit: SubmitHandler<EmailStepFormData> = (data) => submitEmail(data.email);

  return (
    <>
      <form className="mt-8 flex flex-col" onSubmit={handleSubmit(onSubmit)}>
        <div className="space-y-2">
          <Label htmlFor="email">이메일</Label>
          <Input
            id="email"
            type="email"
            placeholder="이메일 주소를 입력해 주세요"
            autoComplete="email"
            disabled={isLoading}
            {...register('email')}
            className={errors.email ? 'border-destructive focus-visible:ring-destructive' : ''}
            data-bwignore="true"
            data-1p-ignore="true"
            data-lpignore="true"
          />
        </div>

        <div className="relative mt-1.5 h-5 w-full">
          <div
            className={`absolute inset-0 transition-all duration-300 ${errors.email || error ? 'translate-y-0 opacity-100' : 'pointer-events-none translate-y-1 opacity-0'}`}
          >
            <p className="text-sm font-medium text-destructive">
              {errors.email?.message || memberErrorMessage(error)}
            </p>
          </div>
        </div>

        <Button
          type="submit"
          className="mt-4 w-full bg-indigo-600 hover:bg-indigo-500"
          disabled={isLoading}
        >
          {isLoading && <Loader2 className="mr-2 h-4 w-4 animate-spin" />}
          {isLoading ? '처리 중...' : '계속하기'}
        </Button>
      </form>

      <div className="mt-6">
        <div className="relative">
          <div className="absolute inset-0 flex items-center">
            <Separator className="w-full" />
          </div>
          <div className="relative flex justify-center text-xs">
            <span className="bg-background px-2 text-muted-foreground">또는</span>
          </div>
        </div>

        <div className="mt-6">
          <GoogleLoginButton onClick={startGoogleLogin} />
        </div>
      </div>

      <div className="mt-4 text-center">
        <p className="text-sm text-muted-foreground">
          이미 계정이 있으신가요?{' '}
          <Link
            href={withRedirectQuery(PATHS.LOGIN, redirectTo)}
            className="font-medium text-indigo-600 hover:text-indigo-500 hover:underline"
          >
            로그인
          </Link>
        </p>
      </div>
    </>
  );
}
