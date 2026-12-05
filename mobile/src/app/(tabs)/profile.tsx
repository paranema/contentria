import { EmptyView } from '@/shared/ui/StateViews';

export default function ProfileScreen() {
  return (
    <EmptyView
      icon="person-outline"
      title="로그인 · 내 정보 준비 중"
      description="2단계에서 Bearer 토큰 기반 로그인과 프로필 관리가 연결됩니다."
    />
  );
}
