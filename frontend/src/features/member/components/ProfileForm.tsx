'use client';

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
import { useQueryClient } from '@tanstack/react-query';
import { changeProfilePictureAction, renameProfileAction } from '../api/profile';
import { memberErrorMessage } from '../errors';
import { memberKeys } from '../hooks/keys';
import { ProfileFormValues, profileSchema } from '../schemas';
import { MyProfile } from '../types';
import { zodResolver } from '@hookform/resolvers/zod';
import { Camera, Loader2, Trash2, UserIcon } from 'lucide-react';
import Image from 'next/image';
import { useRouter } from 'next/navigation';
import { ChangeEvent, useRef, useState, useTransition } from 'react';
import { useForm } from 'react-hook-form';

interface ProfileFormProps {
  initialProfile: MyProfile;
  onUploadPicture?: (file: File) => Promise<string>;
}

export default function ProfileForm({ initialProfile, onUploadPicture }: ProfileFormProps) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const fileInputRef = useRef<HTMLInputElement>(null);
  const [isPending, startTransition] = useTransition();
  const [failure, setFailure] = useState<string | null>(null);
  const [pictureUrl, setPictureUrl] = useState<string | null>(initialProfile.pictureUrl);
  const [isUpdatingPicture, setIsUpdatingPicture] = useState(false);
  const [pictureError, setPictureError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isDirty },
    reset,
  } = useForm<ProfileFormValues>({
    resolver: zodResolver(profileSchema),
    defaultValues: { displayName: initialProfile.displayName },
  });

  const handlePictureSelect = async (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file || !onUploadPicture) return;

    setPictureError(null);
    setIsUpdatingPicture(true);
    try {
      const uploadedUrl = await onUploadPicture(file);
      const result = await changeProfilePictureAction({ pictureUrl: uploadedUrl });
      if (!result.success) {
        setPictureError(memberErrorMessage(result.error));
        return;
      }
      setPictureUrl(result.data.pictureUrl);
      queryClient.setQueryData(memberKeys.profile(), result.data);
      router.refresh();
    } catch (error) {
      setPictureError(
        error instanceof Error ? error.message : '프로필 이미지 업로드에 실패했습니다.'
      );
    } finally {
      setIsUpdatingPicture(false);
    }
  };

  const handlePictureReset = async () => {
    setPictureError(null);
    setIsUpdatingPicture(true);
    try {
      const result = await changeProfilePictureAction({ pictureUrl: null });
      if (!result.success) {
        setPictureError(memberErrorMessage(result.error));
        return;
      }
      setPictureUrl(result.data.pictureUrl);
      queryClient.setQueryData(memberKeys.profile(), result.data);
      router.refresh();
    } finally {
      setIsUpdatingPicture(false);
    }
  };

  const onSubmit = (data: ProfileFormValues) => {
    startTransition(async () => {
      setFailure(null);
      const result = await renameProfileAction(data);
      if (!result.success) {
        setFailure(memberErrorMessage(result.error));
        return;
      }
      reset({ displayName: result.data.displayName });
      queryClient.setQueryData(memberKeys.profile(), result.data);
      router.refresh();
    });
  };

  return (
    <Card className="w-full max-w-2xl">
      <CardHeader>
        <CardTitle>프로필</CardTitle>
        <CardDescription>블로그와 댓글 등에 표시될 공개 프로필 정보입니다.</CardDescription>
      </CardHeader>

      <form onSubmit={handleSubmit(onSubmit)}>
        <CardContent className="space-y-6">
          <div className="space-y-2">
            <Label>프로필 이미지</Label>
            <div className="flex flex-wrap items-center gap-4">
              <div className="relative h-16 w-16 shrink-0 overflow-hidden rounded-full border border-gray-200 bg-gray-100">
                {pictureUrl ? (
                  <Image
                    src={pictureUrl}
                    alt={initialProfile.displayName || '프로필 이미지'}
                    fill
                    sizes="64px"
                    className="object-cover"
                  />
                ) : (
                  <div className="flex h-full w-full items-center justify-center bg-gray-200">
                    <UserIcon className="h-8 w-8 text-gray-500" />
                  </div>
                )}
              </div>

              <div className="flex flex-col gap-1.5">
                <div className="flex flex-wrap items-center gap-2">
                  <input
                    ref={fileInputRef}
                    type="file"
                    accept="image/jpeg,image/png,image/webp,image/gif"
                    onChange={handlePictureSelect}
                    className="hidden"
                  />
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    disabled={isUpdatingPicture}
                    onClick={() => fileInputRef.current?.click()}
                  >
                    {isUpdatingPicture ? (
                      <>
                        <Loader2 className="mr-1.5 h-3.5 w-3.5 animate-spin" />
                        업로드 중...
                      </>
                    ) : (
                      <>
                        <Camera className="mr-1.5 h-3.5 w-3.5" />
                        이미지 변경
                      </>
                    )}
                  </Button>
                  {pictureUrl && (
                    <Button
                      type="button"
                      variant="ghost"
                      size="sm"
                      disabled={isUpdatingPicture}
                      onClick={handlePictureReset}
                      className="text-gray-500 hover:text-red-600"
                    >
                      <Trash2 className="mr-1.5 h-3.5 w-3.5" />
                      기본 이미지로 되돌리기
                    </Button>
                  )}
                </div>
                <p className="text-xs text-muted-foreground">
                  JPEG, PNG, WebP, GIF 형식 (최대 10MB)
                </p>
              </div>
            </div>
            {pictureError && <p className="text-sm font-medium text-red-500">{pictureError}</p>}
          </div>

          <div className="space-y-2">
            <Label htmlFor="displayName">이름</Label>
            <Input
              id="displayName"
              placeholder="블로그와 댓글에 보일 이름"
              disabled={isPending}
              {...register('displayName')}
            />
            {(errors.displayName || failure) && (
              <p className="text-sm font-medium text-red-500">
                {errors.displayName?.message || failure}
              </p>
            )}
          </div>

          <div className="space-y-2">
            <Label htmlFor="email">이메일</Label>
            <Input
              id="email"
              value={initialProfile.email}
              disabled
              className="cursor-not-allowed bg-gray-100 text-gray-500"
            />
            <p className="text-[0.8rem] text-muted-foreground">
              이메일 주소는 아래 이메일 주소 항목에서 바꿉니다.
            </p>
          </div>
        </CardContent>

        <CardFooter className="flex justify-end border-t bg-gray-50/50 px-6 py-4">
          <Button
            type="submit"
            disabled={!isDirty || isPending}
            className="min-w-[100px] bg-indigo-600 text-white hover:bg-indigo-700 disabled:bg-gray-400 disabled:text-gray-700"
          >
            {isPending ? (
              <>
                <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                저장 중...
              </>
            ) : (
              '저장하기'
            )}
          </Button>
        </CardFooter>
      </form>
    </Card>
  );
}
