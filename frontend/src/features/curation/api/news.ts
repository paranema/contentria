import apiServer from '@/shared/api/apiServer';
import { HackerNewsPage } from '../types';

const EMPTY_NEWS_PAGE: HackerNewsPage = {
  trendDate: null,
  hasPreviousDate: false,
  availableDates: [],
  categories: [],
  items: [],
};

interface GetHackerNewsOptions {
  date?: string;
  category?: string;
  limit?: number;
}

/**
 * Hacker News 일간 개발 뉴스와 한국어 AI 요약 목록을 조회합니다.
 * 첫 수집 전이거나 일시 오류가 발생해도 홈 렌더링을 막지 않도록 빈 페이지를 반환합니다.
 */
export async function getHackerNews(options: GetHackerNewsOptions = {}): Promise<HackerNewsPage> {
  const params = new URLSearchParams();
  if (options.date) params.set('date', options.date);
  if (options.category) params.set('category', options.category);
  if (options.limit) params.set('limit', String(options.limit));

  const query = params.toString();
  const path = query ? `/api/curation/hacker-news?${query}` : '/api/curation/hacker-news';

  try {
    return await apiServer.get<HackerNewsPage>(path, {
      requireAuth: false,
      shouldRedirectOn401: false,
      next: { revalidate: 300 },
    });
  } catch {
    return EMPTY_NEWS_PAGE;
  }
}
