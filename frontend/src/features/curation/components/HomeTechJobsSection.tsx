import Link from 'next/link';
import { ArrowRight, Briefcase, ExternalLink, MapPin } from 'lucide-react';
import { PATHS } from '@/shared/constants/paths';
import { TechJobsPage } from '../types';

interface HomeTechJobsSectionProps {
  jobs: TechJobsPage;
}

/**
 * 홈 화면 두 번째 섹션으로 노출하는 테크 기업 엔지니어링 채용 미리보기입니다.
 * 2열 × 3줄(최대 6건)로 컴팩트하게 보여주고 `/jobs` 목록 및 지도 뷰로 연결합니다.
 */
export default function HomeTechJobsSection({ jobs }: HomeTechJobsSectionProps) {
  if (jobs.items.length === 0) {
    return null;
  }

  return (
    <section aria-label="테크 기업 채용" className="mb-8 overflow-x-clip sm:mb-12">
      <div className="mb-3 flex items-center justify-between gap-2 border-b border-gray-200/80 pb-2.5 sm:mb-5 sm:items-end sm:gap-4 sm:pb-4">
        <div className="min-w-0">
          <span className="hidden items-center gap-1.5 text-xs font-bold tracking-wide text-indigo-600 sm:inline-flex">
            <Briefcase className="h-3.5 w-3.5" />
            <span>엔지니어링 커리어</span>
          </span>
          <div className="flex items-center gap-2 sm:mt-1">
            <h2 className="text-lg font-bold tracking-tight text-gray-900 sm:text-2xl">
              테크 기업 채용
            </h2>
            <span className="rounded-full bg-indigo-50 px-2 py-0.5 text-[11px] font-semibold tabular-nums text-indigo-700">
              {jobs.totalOpenCount.toLocaleString()}건
            </span>
          </div>
          <p className="mt-1 hidden break-keep text-sm text-gray-500 sm:block">
            공개 채용 API로 수집한 국내외 테크 기업의 한국 오피스 엔지니어링 공고를 지역·직군별로
            살펴봅니다.
          </p>
        </div>

        <div className="flex shrink-0 items-center gap-3">
          <Link
            href={`${PATHS.JOBS}?view=map`}
            className="hidden items-center gap-1 rounded-lg border border-gray-200 bg-white px-2.5 py-1.5 text-xs font-semibold text-gray-700 transition-colors hover:border-indigo-200 hover:text-indigo-600 sm:inline-flex"
          >
            <MapPin className="h-3.5 w-3.5 text-indigo-500" />
            <span>지도에서 보기</span>
          </Link>
          <Link
            href={PATHS.JOBS}
            className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 transition-colors hover:text-indigo-700"
          >
            <span className="sm:hidden">전체 보기</span>
            <span className="hidden sm:inline">전체 공고 보기</span>
            <ArrowRight className="h-3.5 w-3.5" />
          </Link>
        </div>
      </div>

      {jobs.topTechTags.length > 0 && (
        <div className="mb-3 flex flex-wrap items-center gap-1.5 sm:mb-4">
          {jobs.topTechTags.slice(0, 8).map((item) => (
            <Link
              key={item.tag}
              href={`${PATHS.JOBS}?tech=${encodeURIComponent(item.tag)}`}
              className="inline-flex items-center gap-1 rounded-full border border-gray-200/80 bg-white px-2.5 py-0.5 text-[11px] font-medium text-gray-600 transition-colors hover:border-indigo-200 hover:text-indigo-600"
            >
              <span>#{item.tag}</span>
              <span className="tabular-nums text-gray-400">{item.count}</span>
            </Link>
          ))}
        </div>
      )}

      <div className="grid grid-cols-1 gap-2.5 md:grid-cols-2">
        {jobs.items.slice(0, 6).map((job) => (
          <a
            key={job.id}
            href={job.applyUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="shadow-xs group flex items-start justify-between gap-3 rounded-xl border border-gray-200/80 bg-white px-3.5 py-2.5 transition-colors hover:border-indigo-200 hover:bg-indigo-50/20 sm:px-4 sm:py-3"
          >
            <div className="min-w-0 flex-1">
              <div className="flex flex-wrap items-center gap-1.5 text-[11px]">
                <span className="font-bold text-gray-900">{job.companyNameKo}</span>
                <span className="rounded bg-indigo-50/80 px-1.5 py-0.5 text-[10px] font-semibold text-indigo-700">
                  {job.jobFamily}
                </span>
                <span className="inline-flex items-center gap-0.5 text-gray-400">
                  <MapPin className="h-3 w-3" />
                  {job.officeRegion}
                </span>
              </div>

              <p className="mt-1 truncate text-sm font-semibold text-gray-900 transition-colors group-hover:text-indigo-600">
                {job.title}
              </p>

              {job.techTags.length > 0 && (
                <div className="mt-1.5 flex flex-wrap items-center gap-1">
                  {job.techTags.map((tag) => (
                    <span
                      key={tag}
                      className="rounded bg-slate-100 px-1.5 py-0.5 text-[10px] font-medium text-slate-600"
                    >
                      #{tag}
                    </span>
                  ))}
                </div>
              )}
            </div>

            <ExternalLink className="mt-1 h-3.5 w-3.5 shrink-0 text-gray-300 transition-colors group-hover:text-indigo-600" />
          </a>
        ))}
      </div>
    </section>
  );
}
