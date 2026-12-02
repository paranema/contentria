'use server';

import { subscribeAction } from '@/features/interaction/api/interactions';
import { interactionErrorMessage } from '@/features/interaction/errors';

/**
 * 커피챗 신청 모달에서 구독자 전용 블로그를 즉시 구독할 수 있도록
 * interaction 기능의 구독 액션을 app 조합 계층에서 연결합니다.
 */
export async function subscribeBlogForCoffeeChat(
  blogSlug: string
): Promise<{ ok: true } | { ok: false; message: string }> {
  const result = await subscribeAction(blogSlug);
  if (!result.success) {
    return { ok: false, message: interactionErrorMessage(result.error) };
  }
  return { ok: true };
}
