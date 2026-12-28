'use client';

import { generateAiThumbnailAction, getAiThumbnailQuotaAction } from '@/features/media/api/uploads';
import VideoUpload from '@/features/media/components/VideoUpload';
import { mediaErrorMessage } from '@/features/media/errors';
import { uploadImageToR2 } from '@/features/media/upload/uploadImage';
import { PostEditorClient } from '@/features/publishing/components/dashboard/editor/PostEditorClient';
import { CategoryView, PostView } from '@/features/publishing/types';

interface PostEditorProps {
  blogSlug: string;
  categories: CategoryView[];
  initialData?: PostView;
}

/**
 * publishing의 에디터와 media의 이미지·동영상 업로드 및 AI 썸네일 생성 기능을 결합하는 컴포넌트입니다.
 * 두 피처가 서로 직접 의존하지 않도록 이곳에서 조합하며, 함수 prop을 전달하므로 클라이언트 컴포넌트로 구성합니다.
 */
export default function PostEditor(props: PostEditorProps) {
  return (
    <PostEditorClient
      {...props}
      uploadImage={uploadImageToR2}
      generateAiThumbnail={async ({ title, summary }) => {
        const result = await generateAiThumbnailAction({ title, summary });
        if (!result.success) {
          throw new Error(mediaErrorMessage(result.error));
        }
        return {
          imageUrl: result.data.imageUrl,
          remainingToday: result.data.remainingToday,
          dailyLimit: result.data.dailyLimit,
        };
      }}
      getAiThumbnailQuota={async () => {
        const result = await getAiThumbnailQuotaAction();
        if (!result.success) return null;
        return {
          remainingToday: result.data.remainingToday,
          dailyLimit: result.data.dailyLimit,
          enabled: result.data.enabled,
        };
      }}
      renderVideoField={({ value, onChange }) => <VideoUpload value={value} onChange={onChange} />}
    />
  );
}
