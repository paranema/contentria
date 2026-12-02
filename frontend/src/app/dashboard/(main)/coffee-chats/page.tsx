import type { Metadata } from 'next';
import {
  getCoffeeChatMessages,
  getMyCoffeeChatDetail,
  getMyCoffeeChats,
} from '@/features/coffeechat/api/coffeeChat';
import CoffeeChatWorkspace from '@/features/coffeechat/components/CoffeeChatWorkspace';
import { getMyProfile } from '@/features/member/api/profile';

export const metadata: Metadata = {
  title: '커피챗 | 내 공간',
};

interface DashboardCoffeeChatsPageProps {
  searchParams: Promise<{
    session?: string;
  }>;
}

export default async function DashboardCoffeeChatsPage({
  searchParams,
}: DashboardCoffeeChatsPageProps) {
  const { session: requestedSessionId } = await searchParams;
  const [profile, initialPage] = await Promise.all([getMyProfile(), getMyCoffeeChats('ALL')]);

  const targetSessionId = requestedSessionId ?? initialPage.items[0]?.sessionId ?? null;

  let initialSelected =
    targetSessionId !== null
      ? (initialPage.items.find((item) => item.sessionId === targetSessionId) ?? null)
      : null;

  if (!initialSelected && targetSessionId) {
    initialSelected = await getMyCoffeeChatDetail(targetSessionId);
  }

  const initialMessagePage = initialSelected
    ? await getCoffeeChatMessages(initialSelected.sessionId).catch(() => ({
        messages: [],
        nextCursor: null,
      }))
    : { messages: [], nextCursor: null };

  return (
    <CoffeeChatWorkspace
      currentAccountId={profile.accountId}
      initialPage={initialPage}
      initialSelectedSession={initialSelected}
      initialMessages={initialMessagePage.messages}
      initialMessagesCursor={initialMessagePage.nextCursor}
    />
  );
}
