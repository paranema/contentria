'use server';

import { revalidatePath } from 'next/cache';
import { redirect } from 'next/navigation';
import { ActionResult, toActionError } from '@/shared/api/actionResult';
import { ApiError } from '@/shared/api/apiError';
import apiServer from '@/shared/api/apiServer';
import { PATHS } from '@/shared/constants/paths';

export type AdminRange = '2weeks' | '30days' | '90days';

export interface MemberPlatformSummary {
  totalAccounts: number;
  activeAccounts: number;
  suspendedAccounts: number;
  deletedAccounts: number;
  adminAccounts: number;
  newAccountsRecent: number;
}

export interface PublishingPlatformSummary {
  totalBlogs: number;
  publishedPosts: number;
  privatePosts: number;
  postsPublishedToday: number;
}

export interface PlatformTrafficSummary {
  todayVisitors: number;
  todayViews: number;
  yesterdayVisitors: number;
  yesterdayViews: number;
  totalVisitors: number;
  totalViews: number;
}

export interface DailyTrafficPoint {
  date: string;
  visitors: number;
  views: number;
}

export interface AdminBlogSummary {
  blogId: string;
  slug: string;
  title: string;
}

export interface AdminMemberView {
  accountId: string;
  email: string;
  displayName: string;
  pictureUrl: string | null;
  status: 'ACTIVE' | 'SUSPENDED' | 'DELETED' | string;
  roles: string[];
  providers: string[];
  seedAdmin: boolean;
  blogs: AdminBlogSummary[];
  createdAt: string;
}

export interface AdminMemberListView {
  items: AdminMemberView[];
  page: number;
  totalItems: number;
  totalPages: number;
}

export interface AdminPostView {
  postId: string;
  blogId: string;
  blogSlug: string;
  blogTitle: string;
  authorId: string;
  authorDisplayName: string;
  title: string;
  summary: string;
  slug: string;
  status: 'PUBLISHED' | 'PRIVATE' | string;
  hiddenByAdmin: boolean;
  hasVideo: boolean;
  views: number;
  publishedAt: string | null;
  updatedAt: string;
}

export interface AdminPostListView {
  items: AdminPostView[];
  page: number;
  totalItems: number;
  totalPages: number;
}

export interface AdminBlogView {
  blogId: string;
  slug: string;
  title: string;
  description: string | null;
  ownerId: string;
  ownerDisplayName: string;
  ownerEmail: string;
  ownerStatus: string;
  publishedPostCount: number;
  privatePostCount: number;
  createdAt: string;
}

export interface AdminBlogListView {
  items: AdminBlogView[];
  page: number;
  totalItems: number;
  totalPages: number;
}

export interface PlatformPageTraffic {
  pageKey: string;
  label: string;
  todayViews: number;
  periodVisitors: number;
  periodViews: number;
}

export interface ReferrerTraffic {
  sourceKey: string;
  label: string;
  category: string;
  views: number;
  visitors: number;
}

export interface AdminOverviewView {
  members: MemberPlatformSummary;
  publishing: PublishingPlatformSummary;
  traffic: PlatformTrafficSummary;
  trend: DailyTrafficPoint[];
  pageBreakdown?: PlatformPageTraffic[];
  referrers?: ReferrerTraffic[];
  recentMembers: AdminMemberView[];
  recentPosts: AdminPostView[];
}

const enc = encodeURIComponent;

/**
 * 서버 컴포넌트 렌더링 중 관리자 권한이 회수되었거나 미승인 토큰으로 403이 반환되면
 * 미처리 서버 에러 화면 대신 블로거 대시보드로 안전하게 이동시킵니다.
 */
async function getAdminResource<T>(url: string): Promise<T> {
  try {
    return await apiServer.get<T>(url);
  } catch (error) {
    if (error instanceof ApiError && error.status === 403) {
      redirect(PATHS.DASHBOARD);
    }
    throw error;
  }
}

export async function getAdminOverview(range: AdminRange = '2weeks'): Promise<AdminOverviewView> {
  return getAdminResource<AdminOverviewView>(`/api/admin/overview?range=${enc(range)}`);
}

export async function getAdminMembers(params: {
  q?: string;
  status?: string;
  adminOnly?: boolean;
  page?: number;
  size?: number;
}): Promise<AdminMemberListView> {
  const query = new URLSearchParams({
    page: String(params.page ?? 0),
    size: String(params.size ?? 20),
  });
  if (params.q?.trim()) query.set('q', params.q.trim());
  if (params.status?.trim()) query.set('status', params.status.trim());
  if (params.adminOnly) query.set('adminOnly', 'true');
  return getAdminResource<AdminMemberListView>(`/api/admin/members?${query}`);
}

export async function getAdminPosts(params: {
  q?: string;
  status?: string;
  page?: number;
  size?: number;
}): Promise<AdminPostListView> {
  const query = new URLSearchParams({
    page: String(params.page ?? 0),
    size: String(params.size ?? 20),
  });
  if (params.q?.trim()) query.set('q', params.q.trim());
  if (params.status?.trim()) query.set('status', params.status.trim());
  return getAdminResource<AdminPostListView>(`/api/admin/posts?${query}`);
}

export async function getAdminBlogs(params: {
  q?: string;
  page?: number;
  size?: number;
}): Promise<AdminBlogListView> {
  const query = new URLSearchParams({
    page: String(params.page ?? 0),
    size: String(params.size ?? 20),
  });
  if (params.q?.trim()) query.set('q', params.q.trim());
  return getAdminResource<AdminBlogListView>(`/api/admin/blogs?${query}`);
}

async function mutateAdmin<T>(call: () => Promise<T>): Promise<ActionResult<T>> {
  try {
    const data = await call();
    revalidatePath('/admin');
    revalidatePath('/admin/members');
    revalidatePath('/admin/posts');
    return { success: true, data };
  } catch (error) {
    return toActionError(error);
  }
}

export async function suspendMemberAction(
  accountId: string
): Promise<ActionResult<AdminMemberView>> {
  return mutateAdmin(() =>
    apiServer.post<AdminMemberView>(`/api/admin/members/${enc(accountId)}/suspend`, {})
  );
}

export async function reinstateMemberAction(
  accountId: string
): Promise<ActionResult<AdminMemberView>> {
  return mutateAdmin(() =>
    apiServer.post<AdminMemberView>(`/api/admin/members/${enc(accountId)}/reinstate`, {})
  );
}

export async function grantAdminAction(accountId: string): Promise<ActionResult<AdminMemberView>> {
  return mutateAdmin(() =>
    apiServer.post<AdminMemberView>(`/api/admin/members/${enc(accountId)}/grant-admin`, {})
  );
}

export async function revokeAdminAction(accountId: string): Promise<ActionResult<AdminMemberView>> {
  return mutateAdmin(() =>
    apiServer.post<AdminMemberView>(`/api/admin/members/${enc(accountId)}/revoke-admin`, {})
  );
}

export async function adminHidePostAction(postId: string): Promise<ActionResult<AdminPostView>> {
  return mutateAdmin(() =>
    apiServer.post<AdminPostView>(`/api/admin/posts/${enc(postId)}/hide`, {})
  );
}

export async function adminRepublishPostAction(
  postId: string
): Promise<ActionResult<AdminPostView>> {
  return mutateAdmin(() =>
    apiServer.post<AdminPostView>(`/api/admin/posts/${enc(postId)}/republish`, {})
  );
}

export type CurationRunStatus = 'IDLE' | 'RUNNING' | 'COMPLETED' | 'FAILED';

export interface AdminCurationJobProgress {
  type: string;
  label: string;
  schedule: string;
  status: CurationRunStatus;
  percent: number;
  message: string;
  startedAt: string | null;
  finishedAt: string | null;
}

export async function getAdminCurationStatuses(): Promise<AdminCurationJobProgress[]> {
  return getAdminResource<AdminCurationJobProgress[]>('/api/admin/curation/status');
}

export async function fetchAdminCurationStatusesAction(): Promise<
  ActionResult<AdminCurationJobProgress[]>
> {
  try {
    const data = await apiServer.get<AdminCurationJobProgress[]>('/api/admin/curation/status');
    return { success: true, data };
  } catch (error) {
    return toActionError(error);
  }
}

export async function triggerAdminCurationAction(
  type: string
): Promise<ActionResult<AdminCurationJobProgress>> {
  try {
    const data = await apiServer.post<AdminCurationJobProgress>(
      `/api/admin/curation/${enc(type)}/trigger`,
      {}
    );
    return { success: true, data };
  } catch (error) {
    return toActionError(error);
  }
}
