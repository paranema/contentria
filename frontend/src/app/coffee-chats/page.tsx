import { redirect } from 'next/navigation';
import { PATHS } from '@/shared/constants/paths';

interface LegacyCoffeeChatsRedirectProps {
  searchParams: Promise<{
    session?: string;
  }>;
}

/** 이전 `/coffee-chats` 경로로 진입한 요청을 통합 경로(`/dashboard/coffee-chats`)로 연결합니다. */
export default async function LegacyCoffeeChatsRedirectPage({
  searchParams,
}: LegacyCoffeeChatsRedirectProps) {
  const { session } = await searchParams;
  const target = session
    ? `${PATHS.COFFEE_CHATS}?session=${encodeURIComponent(session)}`
    : PATHS.COFFEE_CHATS;
  redirect(target);
}
