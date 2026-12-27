import type { Metadata } from 'next';
import { Briefcase } from 'lucide-react';
import { getTechJobs } from '@/features/curation/api/techJobs';
import JobsExplorer from '@/features/curation/components/JobsExplorer';

export const metadata: Metadata = {
  title: '테크 기업 채용',
  description:
    '국내외 주요 테크 기업의 한국 오피스 엔지니어링 채용 공고를 직군·기술 스택·지도로 한눈에 살펴보세요.',
};

export default async function TechJobsPage({
  searchParams,
}: {
  searchParams: Promise<{
    view?: string;
    region?: string;
    family?: string;
    tech?: string;
    company?: string;
  }>;
}) {
  const { view, region, family, tech, company } = await searchParams;
  const jobs = await getTechJobs({ limit: 200 });

  return (
    <div className="bg-gray-50/40 py-6 md:py-8">
      <div className="mx-auto max-w-7xl px-4 sm:px-6">
        <div className="mb-5">
          <div className="inline-flex items-center gap-1.5 text-xs font-semibold text-indigo-600">
            <Briefcase className="h-3.5 w-3.5" />
            <span>TECH ENGINEERING CAREERS</span>
          </div>
          <div className="mt-1 flex flex-wrap items-center gap-2.5">
            <h1 className="text-2xl font-extrabold tracking-tight text-gray-900">테크 기업 채용</h1>
            {jobs.totalOpenCount > 0 && (
              <span className="rounded-full bg-indigo-50 px-2.5 py-0.5 text-xs font-bold tabular-nums text-indigo-700">
                진행 중 {jobs.totalOpenCount.toLocaleString()}건
              </span>
            )}
          </div>
          <p className="mt-0.5 break-keep text-sm text-gray-500">
            매일 오전 7시 40분(KST) 공개 채용 보드 API(Greenhouse · Ashby · Lever)에서 수집한 국내외
            테크 기업의 한국 오피스 엔지니어링 공고입니다.
          </p>
        </div>

        <JobsExplorer
          initialData={jobs}
          initialView={view === 'map' ? 'map' : 'list'}
          initialRegion={region?.trim() || null}
          initialFamily={family?.trim() || null}
          initialTech={tech?.trim() || null}
          initialCompany={company?.trim() || null}
        />

        <p className="mt-6 text-center text-xs text-gray-400">
          각 공고 클릭 시 해당 기업의 공식 채용 페이지로 이동합니다.
        </p>
      </div>
    </div>
  );
}
