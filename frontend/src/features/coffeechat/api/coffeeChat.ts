'use server';

import { ActionResult, toActionError } from '@/shared/api/actionResult';
import apiServer from '@/shared/api/apiServer';
import {
  BlogCoffeeChatSetting,
  CoffeeChatAudience,
  CoffeeChatListFilter,
  CoffeeChatMessage,
  CoffeeChatMessagePage,
  CoffeeChatSessionItem,
  CoffeeChatSessionPage,
  CoffeeChatSessionSummary,
} from '../types';

/** 공개 블로그 및 게시글 하단에서 커피챗 설정과 호출자의 열린 세션 유무를 조회합니다. */
export async function getBlogCoffeeChatSetting(
  blogSlug: string
): Promise<BlogCoffeeChatSetting | null> {
  try {
    return await apiServer.get<BlogCoffeeChatSetting>(
      `/api/blogs/${encodeURIComponent(blogSlug)}/coffee-chat-setting`,
      { shouldRedirectOn401: false }
    );
  } catch {
    return null;
  }
}

export async function updateBlogCoffeeChatSettingAction(
  blogSlug: string,
  payload: {
    enabled: boolean;
    audience: CoffeeChatAudience;
    intro: string | null;
  }
): Promise<ActionResult<BlogCoffeeChatSetting>> {
  try {
    const data = await apiServer.put<BlogCoffeeChatSetting>(
      `/api/me/blogs/${encodeURIComponent(blogSlug)}/coffee-chat-setting`,
      payload
    );
    return { success: true, data };
  } catch (error) {
    return toActionError(error);
  }
}

export async function requestCoffeeChatAction(
  blogSlug: string,
  payload: {
    originPostId?: string | null;
    applicationMessage: string;
  }
): Promise<ActionResult<CoffeeChatSessionSummary>> {
  try {
    const data = await apiServer.post<CoffeeChatSessionSummary>(
      `/api/blogs/${encodeURIComponent(blogSlug)}/coffee-chats`,
      {
        originPostId: payload.originPostId ?? null,
        applicationMessage: payload.applicationMessage,
      }
    );
    return { success: true, data };
  } catch (error) {
    return toActionError(error);
  }
}

export async function getMyCoffeeChats(
  filter: CoffeeChatListFilter = 'ALL',
  cursor?: string | null
): Promise<CoffeeChatSessionPage> {
  const params = new URLSearchParams({ filter });
  if (cursor) params.set('cursor', cursor);
  return apiServer.get<CoffeeChatSessionPage>(`/api/me/coffee-chats?${params.toString()}`);
}

export async function getMyCoffeeChatDetail(
  sessionId: string
): Promise<CoffeeChatSessionItem | null> {
  try {
    return await apiServer.get<CoffeeChatSessionItem>(
      `/api/me/coffee-chats/${encodeURIComponent(sessionId)}`
    );
  } catch {
    return null;
  }
}

export async function getCoffeeChatUnreadCount(): Promise<number | null> {
  try {
    const answer = await apiServer.get<{ count: number }>('/api/me/coffee-chats/unread-count', {
      shouldRedirectOn401: false,
    });
    return answer.count;
  } catch {
    return null;
  }
}

export async function getCoffeeChatMessages(
  sessionId: string,
  cursor?: string | null
): Promise<CoffeeChatMessagePage> {
  const query = cursor ? `?cursor=${encodeURIComponent(cursor)}` : '';
  return apiServer.get<CoffeeChatMessagePage>(
    `/api/me/coffee-chats/${encodeURIComponent(sessionId)}/messages${query}`
  );
}

export async function sendCoffeeChatMessageAction(
  sessionId: string,
  body: string
): Promise<ActionResult<CoffeeChatMessage>> {
  try {
    const data = await apiServer.post<CoffeeChatMessage>(
      `/api/me/coffee-chats/${encodeURIComponent(sessionId)}/messages`,
      { body }
    );
    return { success: true, data };
  } catch (error) {
    return toActionError(error);
  }
}

export async function acceptCoffeeChatAction(
  sessionId: string
): Promise<ActionResult<CoffeeChatSessionSummary>> {
  try {
    const data = await apiServer.post<CoffeeChatSessionSummary>(
      `/api/me/coffee-chats/${encodeURIComponent(sessionId)}/accept`,
      {}
    );
    return { success: true, data };
  } catch (error) {
    return toActionError(error);
  }
}

export async function declineCoffeeChatAction(
  sessionId: string,
  reason?: string | null
): Promise<ActionResult<CoffeeChatSessionSummary>> {
  try {
    const data = await apiServer.post<CoffeeChatSessionSummary>(
      `/api/me/coffee-chats/${encodeURIComponent(sessionId)}/decline`,
      { reason: reason?.trim() ? reason.trim() : null }
    );
    return { success: true, data };
  } catch (error) {
    return toActionError(error);
  }
}

export async function cancelCoffeeChatAction(
  sessionId: string
): Promise<ActionResult<CoffeeChatSessionSummary>> {
  try {
    const data = await apiServer.post<CoffeeChatSessionSummary>(
      `/api/me/coffee-chats/${encodeURIComponent(sessionId)}/cancel`,
      {}
    );
    return { success: true, data };
  } catch (error) {
    return toActionError(error);
  }
}

export async function completeCoffeeChatAction(
  sessionId: string
): Promise<ActionResult<CoffeeChatSessionSummary>> {
  try {
    const data = await apiServer.post<CoffeeChatSessionSummary>(
      `/api/me/coffee-chats/${encodeURIComponent(sessionId)}/complete`,
      {}
    );
    return { success: true, data };
  } catch (error) {
    return toActionError(error);
  }
}

export async function markCoffeeChatReadAction(sessionId: string): Promise<ActionResult<void>> {
  try {
    await apiServer.post<void>(`/api/me/coffee-chats/${encodeURIComponent(sessionId)}/read`, {});
    return { success: true, data: undefined };
  } catch (error) {
    return toActionError(error);
  }
}
