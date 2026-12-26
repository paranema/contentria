import apiServer from '@/shared/api/apiServer';
import { AssemblyBillPage } from '../types';

const EMPTY_ASSEMBLY_BILL_PAGE: AssemblyBillPage = {
  trendDate: null,
  availableDates: [],
  categories: [],
  items: [],
};

interface GetAssemblyBillsOptions {
  date?: string;
  category?: string;
  limit?: number;
}

/**
 * 열린국회정보 일간 발의 법률안과 쉬운 한국어 요약 목록을 조회합니다.
 * 첫 수집 전이거나 일시 오류가 발생해도 홈 렌더링을 막지 않도록 빈 페이지를 반환합니다.
 */
export async function getAssemblyBills(
  options: GetAssemblyBillsOptions = {}
): Promise<AssemblyBillPage> {
  const params = new URLSearchParams();
  if (options.date) params.set('date', options.date);
  if (options.category) params.set('category', options.category);
  if (options.limit) params.set('limit', String(options.limit));

  const query = params.toString();
  const path = query ? `/api/curation/assembly-bills?${query}` : '/api/curation/assembly-bills';

  try {
    return await apiServer.get<AssemblyBillPage>(path, {
      requireAuth: false,
      shouldRedirectOn401: false,
      next: { revalidate: 300 },
    });
  } catch {
    return EMPTY_ASSEMBLY_BILL_PAGE;
  }
}
