'use client';

import { uploadImageToR2 } from '@/features/media/upload/uploadImage';
import ProfileForm from '@/features/member/components/ProfileForm';
import { MyProfile } from '@/features/member/types';

interface ProfileSettingsCardProps {
  initialProfile: MyProfile;
}

/**
 * `member`와 `media` 기능을 조합하는 앱 계층 래퍼입니다.
 * 프로필 이미지 업로드 함수(`uploadImageToR2`)를 주입해 기능 간 직접 참조를 방지합니다.
 */
export default function ProfileSettingsCard({ initialProfile }: ProfileSettingsCardProps) {
  return <ProfileForm initialProfile={initialProfile} onUploadPicture={uploadImageToR2} />;
}
