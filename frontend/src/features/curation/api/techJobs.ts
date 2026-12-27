import apiServer from '@/shared/api/apiServer';
import { TechJobsPage } from '../types';

const EMPTY_TECH_JOBS_PAGE: TechJobsPage = {
  totalOpenCount: 0,
  lastUpdatedAt: null,
  regions: [],
  families: [],
  topTechTags: [],
  companies: [],
  items: [],
};

interface GetTechJobsOptions {
  region?: string;
  family?: string;
  company?: string;
  tech?: string;
  q?: string;
  limit?: number;
}

/**
 * 테크 기업 한국 오피스 엔지니어링 채용 공고와 지역·기술 스택 통계를 조회합니다.
 */
export async function getTechJobs(options: GetTechJobsOptions = {}): Promise<TechJobsPage> {
  const params = new URLSearchParams();
  if (options.region) params.set('region', options.region);
  if (options.family) params.set('family', options.family);
  if (options.company) params.set('company', options.company);
  if (options.tech) params.set('tech', options.tech);
  if (options.q) params.set('q', options.q);
  if (options.limit) params.set('limit', String(options.limit));

  const query = params.toString();
  const path = query ? `/api/curation/jobs?${query}` : '/api/curation/jobs';

  try {
    return await apiServer.get<TechJobsPage>(path, {
      requireAuth: false,
      shouldRedirectOn401: false,
      next: { revalidate: 300 },
    });
  } catch {
    return EMPTY_TECH_JOBS_PAGE;
  }
}
