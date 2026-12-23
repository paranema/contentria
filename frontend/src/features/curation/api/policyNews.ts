import apiServer from '@/shared/api/apiServer';
import { PolicyNewsPage } from '../types';

const EMPTY_POLICY_NEWS_PAGE: PolicyNewsPage = {
  trendDate: null,
  availableDates: [],
  categories: [],
  items: [],
};

interface GetPolicyNewsOptions {
  date?: string;
  category?: string;
  limit?: number;
}

/**
 * 대한민국 정책브리핑 일간 정책뉴스와 핵심 요약 목록을 조회합니다.
 * 첫 수집 전이거나 일시 오류가 발생해도 홈 렌더링을 막지 않도록 빈 페이지를 반환합니다.
 */
export async function getPolicyNews(options: GetPolicyNewsOptions = {}): Promise<PolicyNewsPage> {
  const params = new URLSearchParams();
  if (options.date) params.set('date', options.date);
  if (options.category) params.set('category', options.category);
  if (options.limit) params.set('limit', String(options.limit));

  const query = params.toString();
  const path = query ? `/api/curation/policy-news?${query}` : '/api/curation/policy-news';

  try {
    return await apiServer.get<PolicyNewsPage>(path, {
      requireAuth: false,
      shouldRedirectOn401: false,
      next: { revalidate: 300 },
    });
  } catch {
    return EMPTY_POLICY_NEWS_PAGE;
  }
}
