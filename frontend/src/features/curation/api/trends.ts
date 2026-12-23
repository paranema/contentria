import apiServer from '@/shared/api/apiServer';
import { GithubTrendsPage } from '../types';

const EMPTY_TRENDS_PAGE: GithubTrendsPage = {
  trendDate: null,
  hasPreviousDate: false,
  availableDates: [],
  languages: [],
  items: [],
};

interface GetGithubTrendsOptions {
  date?: string;
  language?: string;
  limit?: number;
}

/**
 * GitHub Trending 일간 순위와 한국어 요약 목록을 조회합니다.
 * 백엔드가 아직 첫 수집을 수행하지 않았거나 일시 오류가 발생해도 홈 렌더링을 막지 않도록 빈 페이지를 반환합니다.
 */
export async function getGithubTrends(
  options: GetGithubTrendsOptions = {}
): Promise<GithubTrendsPage> {
  const params = new URLSearchParams();
  if (options.date) params.set('date', options.date);
  if (options.language) params.set('language', options.language);
  if (options.limit) params.set('limit', String(options.limit));

  const query = params.toString();
  const path = query ? `/api/curation/github-trends?${query}` : '/api/curation/github-trends';

  try {
    return await apiServer.get<GithubTrendsPage>(path, {
      requireAuth: false,
      shouldRedirectOn401: false,
      next: { revalidate: 300 },
    });
  } catch {
    return EMPTY_TRENDS_PAGE;
  }
}
