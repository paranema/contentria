'use server';

import { ActionResult, toActionError } from '@/shared/api/actionResult';
import { ApiError } from '@/shared/api/apiError';
import apiServer from '@/shared/api/apiServer';
import { revalidatePath } from 'next/cache';
import { cookies } from 'next/headers';
import { cache } from 'react';
import { BlogView, ChangeBlogSettingsRequest, CreateBlogRequest } from '../types';

const ACTIVE_BLOG_COOKIE = 'activeBlogSlug';
const ACTIVE_BLOG_COOKIE_MAX_AGE = 60 * 60 * 24 * 365;

/** 로그인한 회원의 블로그 목록을 생성순으로 조회합니다. */
export const getMyBlogs = cache(async () => apiServer.get<BlogView[]>('/api/me/blogs'));

/**
 * 로그인한 회원의 전체 블로그 목록과 현재 선택된 활성 블로그를 함께 반환합니다.
 * 저장된 쿠키의 슬러그가 보유 목록에 없거나 삭제된 경우 첫 번째 블로그로 자동 대체합니다.
 */
export const getActiveBlog = cache(
  async (): Promise<{ blogs: BlogView[]; activeBlog: BlogView | null }> => {
    const blogs = await getMyBlogs();
    if (blogs.length === 0) {
      return { blogs: [], activeBlog: null };
    }
    const store = await cookies();
    const savedSlug = store.get(ACTIVE_BLOG_COOKIE)?.value;
    const activeBlog =
      (savedSlug ? blogs.find((b) => b.slug === savedSlug) : undefined) ?? blogs[0];
    return { blogs, activeBlog };
  }
);

/**
 * 헤더 등 공개 화면에서 활성 블로그를 조회할 때 사용합니다.
 * 로그아웃 직후나 세션 만료 시 `401`이 반환되어도 로그인 페이지로 강제 이동하지 않고 빈 결과를 반환합니다.
 */
export async function getActiveBlogOrNull(): Promise<{
  blogs: BlogView[];
  activeBlog: BlogView | null;
}> {
  try {
    const blogs = await apiServer.get<BlogView[]>('/api/me/blogs', {
      shouldRedirectOn401: false,
    });
    if (blogs.length === 0) {
      return { blogs: [], activeBlog: null };
    }
    const store = await cookies();
    const savedSlug = store.get(ACTIVE_BLOG_COOKIE)?.value;
    const activeBlog =
      (savedSlug ? blogs.find((b) => b.slug === savedSlug) : undefined) ?? blogs[0];
    return { blogs, activeBlog };
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) {
      return { blogs: [], activeBlog: null };
    }
    throw error;
  }
}

/** 대시보드에서 운영할 활성 블로그를 전환하고 쿠키에 저장합니다. */
export async function selectActiveBlogAction(slug: string): Promise<ActionResult<BlogView>> {
  try {
    const blogs = await apiServer.get<BlogView[]>('/api/me/blogs');
    const target = blogs.find((blog) => blog.slug === slug);
    if (!target) {
      return {
        success: false,
        error: {
          name: 'ApiError',
          code: 'BLOG_NOT_FOUND',
          status: 404,
          message: '블로그를 찾을 수 없습니다.',
        },
      };
    }
    const store = await cookies();
    store.set(ACTIVE_BLOG_COOKIE, target.slug, {
      path: '/',
      maxAge: ACTIVE_BLOG_COOKIE_MAX_AGE,
      sameSite: 'lax',
    });
    revalidatePath('/dashboard', 'layout');
    return { success: true, data: target };
  } catch (error) {
    return toActionError(error);
  }
}

/** 슬러그로 공개 블로그를 조회하며, 블로그가 없으면 null을 반환합니다. */
export const getBlog = cache(async (slug: string): Promise<BlogView | null> => {
  try {
    return await apiServer.get<BlogView>(`/api/blogs/${encodeURIComponent(slug)}`, {
      requireAuth: false,
    });
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) return null;
    throw error;
  }
});

/** 새 블로그를 생성하고 즉시 활성 블로그로 선택합니다. 샘플 카테고리와 임시 글이 함께 만들어집니다. (흐름 1) */
export async function createBlogAction(
  request: CreateBlogRequest
): Promise<ActionResult<BlogView>> {
  try {
    const blog = await apiServer.post<BlogView>('/api/blogs', request);
    const store = await cookies();
    store.set(ACTIVE_BLOG_COOKIE, blog.slug, {
      path: '/',
      maxAge: ACTIVE_BLOG_COOKIE_MAX_AGE,
      sameSite: 'lax',
    });
    revalidatePath('/dashboard', 'layout');
    revalidatePath('/');
    return { success: true, data: blog };
  } catch (error) {
    return toActionError(error);
  }
}

/** 블로그 제목과 설명을 변경합니다. 슬러그는 변경할 수 없습니다. */
export async function changeBlogSettingsAction(
  slug: string,
  request: ChangeBlogSettingsRequest
): Promise<ActionResult<BlogView>> {
  try {
    const blog = await apiServer.patch<BlogView>(`/api/blogs/${encodeURIComponent(slug)}`, request);
    revalidatePath('/dashboard/settings');
    revalidatePath('/dashboard', 'layout');
    return { success: true, data: blog };
  } catch (error) {
    return toActionError(error);
  }
}

/** 본인 소유의 블로그와 하위 게시글·카테고리를 영구 삭제하고 남은 블로그로 활성 쿠키를 정리합니다. */
export async function deleteBlogAction(
  slug: string
): Promise<ActionResult<{ remainingCount: number; nextBlogSlug: string | null }>> {
  try {
    await apiServer.delete<void>(`/api/me/blogs/${encodeURIComponent(slug)}`);
    const remaining = await apiServer.get<BlogView[]>('/api/me/blogs').catch(() => []);
    const nextBlog = remaining[0] ?? null;
    const store = await cookies();
    if (nextBlog) {
      store.set(ACTIVE_BLOG_COOKIE, nextBlog.slug, {
        path: '/',
        maxAge: ACTIVE_BLOG_COOKIE_MAX_AGE,
        sameSite: 'lax',
      });
    } else {
      store.delete(ACTIVE_BLOG_COOKIE);
    }
    revalidatePath('/dashboard', 'layout');
    revalidatePath('/');
    return {
      success: true,
      data: { remainingCount: remaining.length, nextBlogSlug: nextBlog?.slug ?? null },
    };
  } catch (error) {
    return toActionError(error);
  }
}
