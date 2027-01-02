'use client';

import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import Link from 'next/link';
import {
  ArrowLeft,
  Briefcase,
  ChevronRight,
  ExternalLink,
  MapPin,
  PenSquare,
  Sparkles,
  X,
} from 'lucide-react';
import { PATHS } from '@/shared/constants/paths';
import type { JobCompanySummary, TechJobItem, TechJobsPage } from '../types';
import CompanyFinancialsCard from './CompanyFinancialsCard';
import JobsFilterBar from './JobsFilterBar';
import KakaoCompanyMiniMap from './KakaoCompanyMiniMap';
import KakaoJobsMap from './KakaoJobsMap';

interface JobsExplorerProps {
  initialData: TechJobsPage;
  initialView?: 'list' | 'map';
  initialRegion?: string | null;
  initialFamily?: string | null;
  initialCompany?: string | null;
  initialJobId?: string | null;
}

const FAMILY_ORDER = [
  '백엔드',
  '인프라',
  '프론트엔드',
  'AI',
  '데이터',
  '모바일',
  '임베디드',
  '하드웨어',
  '보안',
  'QA',
  '기타',
];

const CAREER_ORDER = ['신입', '경력', '경력무관', '인턴'];

function sortFamilies(families: Iterable<string>): string[] {
  return Array.from(new Set(families)).sort((a, b) => {
    const ai = FAMILY_ORDER.indexOf(a);
    const bi = FAMILY_ORDER.indexOf(b);
    return (ai === -1 ? 99 : ai) - (bi === -1 ? 99 : bi);
  });
}

interface CompanyEntry {
  company: JobCompanySummary;
  jobs: TechJobItem[];
  families: string[];
}

function JobDetailContent({
  job,
  onClose,
  showHeaderCta = false,
}: {
  job: TechJobItem;
  onClose?: () => void;
  showHeaderCta?: boolean;
}) {
  return (
    <>
      <div className="flex items-start justify-between gap-4 border-b border-gray-100 pb-5">
        <div className="min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-1.5 text-xs">
            <span className="font-bold text-gray-900">{job.companyNameKo}</span>
            <span className="rounded-full bg-indigo-50 px-2.5 py-0.5 text-[11px] font-semibold text-indigo-700">
              {job.jobFamily}
            </span>
            {job.careerLabel ? (
              <span className="rounded-full bg-emerald-50 px-2.5 py-0.5 text-[11px] font-semibold text-emerald-700">
                {job.careerLabel}
              </span>
            ) : job.problemKo ? (
              <span className="rounded-full bg-gray-100 px-2.5 py-0.5 text-[11px] font-medium text-gray-500">
                경력 미기재
              </span>
            ) : null}
            <span className="inline-flex items-center gap-0.5 text-gray-400">
              <MapPin className="h-3 w-3" />
              {job.officeRegion}
            </span>
          </div>

          <h2
            id={onClose ? 'job-jd-modal-title' : undefined}
            className="mt-2 break-keep text-lg font-extrabold leading-snug tracking-tight text-gray-900 sm:text-xl"
          >
            {job.title}
          </h2>

          {showHeaderCta && (
            <div className="mt-4 flex flex-wrap items-center gap-2">
              <a
                href={job.applyUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1.5 rounded-xl bg-indigo-600 px-4 py-2 text-xs font-semibold text-white shadow-sm transition-colors hover:bg-indigo-700"
              >
                <span>공식 채용 페이지에서 보기</span>
                <ExternalLink className="h-3.5 w-3.5" />
              </a>
            </div>
          )}
        </div>

        {onClose && (
          <button
            type="button"
            onClick={onClose}
            aria-label="닫기"
            className="rounded-lg p-1.5 text-gray-400 transition-colors hover:bg-gray-100 hover:text-gray-700"
          >
            <X className="h-4 w-4" />
          </button>
        )}
      </div>

      <div className="mt-5 space-y-5">
        {job.problemKo ? (
          <>
            <section className="rounded-xl border border-slate-200/70 bg-slate-50/80 p-4">
              <h3 className="text-xs font-bold text-slate-900">해결하는 문제</h3>
              <p className="mt-1.5 break-keep text-sm leading-relaxed text-slate-700">
                {job.problemKo}
              </p>
            </section>

            {job.roleKo && (
              <section>
                <h3 className="text-xs font-bold text-gray-900">주요 역할</h3>
                <p className="mt-1.5 break-keep text-sm leading-relaxed text-gray-700">
                  {job.roleKo}
                </p>
              </section>
            )}

            {job.expectations && job.expectations.length > 0 && (
              <section>
                <h3 className="text-xs font-bold text-gray-900">기대하는 경험</h3>
                <ul className="mt-2 space-y-2">
                  {job.expectations.map((item) => (
                    <li
                      key={item}
                      className="flex items-start gap-2.5 break-keep text-sm leading-relaxed text-gray-700"
                    >
                      <span className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-indigo-500" />
                      <span>{item}</span>
                    </li>
                  ))}
                </ul>
              </section>
            )}

            {job.blogTopicKo && (
              <section className="rounded-xl border border-indigo-100 bg-indigo-50/50 p-4">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="inline-flex items-center gap-1.5 text-xs font-bold text-indigo-900">
                    <Sparkles className="h-3.5 w-3.5 text-indigo-600" />
                    <span>추천 블로그 글 주제</span>
                  </div>
                  <Link
                    href={PATHS.NEW_POST}
                    className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 transition-colors hover:text-indigo-800"
                  >
                    <PenSquare className="h-3.5 w-3.5" />
                    <span>이 주제로 글쓰기</span>
                  </Link>
                </div>
                <p className="mt-1.5 break-keep text-sm leading-relaxed text-indigo-950/80">
                  {job.blogTopicKo}
                </p>
              </section>
            )}
          </>
        ) : (
          <div className="rounded-xl border border-gray-100 bg-gray-50/80 px-5 py-7 text-center">
            <Sparkles className="mx-auto h-5 w-5 text-gray-400" />
            <p className="mt-2 text-sm font-semibold text-gray-800">
              JD AI 분석이 아직 준비 중입니다
            </p>
            <p className="mt-1 break-keep text-xs leading-relaxed text-gray-500">
              매일 배치에서 순차적으로 자동 분석됩니다. 공식 채용 페이지에서 원문을 바로 확인하실 수
              있습니다.
            </p>
          </div>
        )}
      </div>

      {onClose && (
        <div className="mt-5 flex items-center justify-end gap-2 border-t border-gray-100 pt-4">
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg border border-gray-200 px-3.5 py-2 text-xs font-semibold text-gray-600 transition-colors hover:bg-gray-50"
          >
            닫기
          </button>
          <a
            href={job.applyUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 px-4 py-2 text-xs font-semibold text-white transition-colors hover:bg-indigo-700"
          >
            <span>공식 채용 페이지에서 보기</span>
            <ExternalLink className="h-3.5 w-3.5" />
          </a>
        </div>
      )}
    </>
  );
}

/**
 * `/jobs` 페이지의 2단계 탐색을 관리합니다.
 * - 1단계: 기업 목록 + 전체 오피스 위치 지도 (호버 시 마커만 부드럽게 강조)
 * - 2단계: 좌측 기업 공고 목록 + 우측 공고 상세 패널 및 단일 기업 줌인 미니 지도
 */
export default function JobsExplorer({
  initialData,
  initialView = 'list',
  initialRegion = null,
  initialFamily = null,
  initialCompany = null,
  initialJobId = null,
}: JobsExplorerProps) {
  const [mobileView, setMobileView] = useState<'list' | 'map'>(initialView);
  const [selectedRegions, setSelectedRegions] = useState<string[]>(() =>
    initialRegion ? [initialRegion] : []
  );
  const [selectedFamily, setSelectedFamily] = useState<string | null>(initialFamily);
  const [selectedCareers, setSelectedCareers] = useState<string[]>([]);
  const [selectedCompany, setSelectedCompany] = useState<string | null>(initialCompany);
  const [hoveredCompany, setHoveredCompany] = useState<string | null>(null);
  const [selectedJob, setSelectedJob] = useState<TechJobItem | null>(() =>
    initialJobId ? (initialData.items.find((item) => item.id === initialJobId) ?? null) : null
  );
  const [mobileModalJob, setMobileModalJob] = useState<TechJobItem | null>(null);

  const listScrollYRef = useRef<number | null>(null);
  const shouldRestoreScrollRef = useRef(false);
  const prevSelectedCompanyRef = useRef<string | null>(initialCompany);

  const syncUrlParams = useCallback(
    (companySlug: string | null, jobId: string | null, mode: 'push' | 'replace') => {
      if (typeof window === 'undefined') return;
      const url = new URL(window.location.href);
      if (companySlug) {
        url.searchParams.set('company', companySlug);
      } else {
        url.searchParams.delete('company');
      }
      if (companySlug && jobId) {
        url.searchParams.set('job', jobId);
      } else {
        url.searchParams.delete('job');
      }
      const next = `${url.pathname}${url.search}${url.hash}`;
      const current = `${window.location.pathname}${window.location.search}${window.location.hash}`;
      if (next === current) return;
      if (mode === 'push') {
        window.history.pushState(null, '', next);
      } else {
        window.history.replaceState(null, '', next);
      }
    },
    []
  );

  const selectCompany = useCallback(
    (slug: string | null, options?: { restoreScroll?: boolean; skipHistory?: boolean }) => {
      if (slug !== null) {
        if (prevSelectedCompanyRef.current === null && typeof window !== 'undefined') {
          listScrollYRef.current = window.scrollY;
        }
        shouldRestoreScrollRef.current = false;
        setHoveredCompany(null);
      } else {
        shouldRestoreScrollRef.current = Boolean(options?.restoreScroll);
      }
      setSelectedCompany(slug);
      setSelectedJob(null);
      setMobileModalJob(null);
      if (!options?.skipHistory) {
        syncUrlParams(slug, null, 'push');
      }
    },
    [syncUrlParams]
  );

  const selectJob = useCallback(
    (job: TechJobItem, openMobileModal: boolean) => {
      setSelectedJob(job);
      if (openMobileModal) {
        setMobileModalJob(job);
      }
      syncUrlParams(job.companySlug, job.id, 'replace');
    },
    [syncUrlParams]
  );

  // 브라우저 뒤로가기·앞으로가기 시 URL 쿼리(?company=...&job=...)와 1·2단계 상태를 동기화합니다.
  useEffect(() => {
    const handlePopState = () => {
      const params = new URLSearchParams(window.location.search);
      const companyParam = params.get('company')?.trim() || null;
      const jobParam = params.get('job')?.trim() || null;
      if (companyParam === null) {
        shouldRestoreScrollRef.current = true;
      }
      setSelectedCompany(companyParam);
      setSelectedJob(
        companyParam && jobParam
          ? (initialData.items.find(
              (item) => item.companySlug === companyParam && item.id === jobParam
            ) ?? null)
          : null
      );
      setMobileModalJob(null);
    };
    window.addEventListener('popstate', handlePopState);
    return () => window.removeEventListener('popstate', handlePopState);
  }, [initialData.items]);

  useEffect(() => {
    const prev = prevSelectedCompanyRef.current;
    prevSelectedCompanyRef.current = selectedCompany;

    if (selectedCompany !== null && prev !== selectedCompany) {
      window.scrollTo(0, 0);
      return;
    }

    if (selectedCompany === null && prev !== null && shouldRestoreScrollRef.current) {
      const savedY = listScrollYRef.current;
      shouldRestoreScrollRef.current = false;
      listScrollYRef.current = null;
      if (savedY !== null) {
        requestAnimationFrame(() => window.scrollTo(0, savedY));
      }
    }
  }, [selectedCompany]);

  useEffect(() => {
    if (!mobileModalJob) return;
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setMobileModalJob(null);
      }
    };
    const isMobileViewport = window.matchMedia('(max-width: 1023px)').matches;
    const originalOverflow = document.body.style.overflow;
    if (isMobileViewport) {
      document.body.style.overflow = 'hidden';
    }
    window.addEventListener('keydown', handleKeyDown);
    return () => {
      if (isMobileViewport) {
        document.body.style.overflow = originalOverflow;
      }
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, [mobileModalJob]);

  const availableCareers = useMemo(() => {
    const present = new Set(initialData.items.map((item) => item.careerLevel).filter(Boolean));
    return CAREER_ORDER.filter((level) => present.has(level));
  }, [initialData.items]);

  const filteredByFacet = useMemo(() => {
    return initialData.items.filter((item) => {
      if (selectedRegions.length > 0 && !selectedRegions.includes(item.officeRegion)) return false;
      if (selectedFamily && item.jobFamily !== selectedFamily) return false;
      if (
        selectedCareers.length > 0 &&
        (!item.careerLevel || !selectedCareers.includes(item.careerLevel))
      ) {
        return false;
      }
      return true;
    });
  }, [initialData.items, selectedCareers, selectedFamily, selectedRegions]);

  const companyEntries = useMemo<CompanyEntry[]>(() => {
    const jobsBySlug = new Map<string, TechJobItem[]>();
    for (const item of filteredByFacet) {
      const list = jobsBySlug.get(item.companySlug);
      if (list) {
        list.push(item);
      } else {
        jobsBySlug.set(item.companySlug, [item]);
      }
    }

    const companyMeta = new Map(initialData.companies.map((c) => [c.slug, c]));
    const result: CompanyEntry[] = [];
    for (const [slug, jobs] of jobsBySlug.entries()) {
      const base = companyMeta.get(slug);
      if (!base) continue;
      result.push({
        company: { ...base, openCount: jobs.length },
        jobs,
        families: sortFamilies(jobs.map((j) => j.jobFamily)),
      });
    }
    return result.sort((a, b) => b.jobs.length - a.jobs.length);
  }, [filteredByFacet, initialData.companies]);

  const mapCompanies = useMemo(
    () => companyEntries.map((entry) => entry.company),
    [companyEntries]
  );

  const selectedEntry = useMemo(
    () =>
      selectedCompany
        ? (companyEntries.find((e) => e.company.slug === selectedCompany) ?? null)
        : null,
    [companyEntries, selectedCompany]
  );

  const activeJob = useMemo(() => {
    if (!selectedEntry) return null;
    if (selectedJob && selectedEntry.jobs.some((j) => j.id === selectedJob.id)) {
      return selectedJob;
    }
    return selectedEntry.jobs[0] ?? null;
  }, [selectedEntry, selectedJob]);

  const resetFilters = () => {
    setSelectedRegions([]);
    setSelectedFamily(null);
    setSelectedCareers([]);
    selectCompany(null);
  };

  const handleChangeRegions = (regions: string[]) => {
    setSelectedRegions(regions);
    selectCompany(null);
  };

  const handleToggleRegion = (region: string) => {
    setSelectedRegions((prev) =>
      prev.includes(region) ? prev.filter((r) => r !== region) : [...prev, region]
    );
    selectCompany(null);
  };

  const scrollToMiniMap = () => {
    const el = document.getElementById('company-office-mini-map');
    el?.scrollIntoView({ behavior: 'smooth', block: 'center' });
  };

  return (
    <div>
      <JobsFilterBar
        families={initialData.families}
        regions={initialData.regions}
        careers={availableCareers}
        selectedFamily={selectedFamily}
        selectedRegions={selectedRegions}
        selectedCareers={selectedCareers}
        companyCount={companyEntries.length}
        jobCount={filteredByFacet.length}
        hasSelectedCompany={Boolean(selectedEntry)}
        mobileView={mobileView}
        onSelectFamily={setSelectedFamily}
        onChangeRegions={handleChangeRegions}
        onChangeCareers={setSelectedCareers}
        onResetFilters={resetFilters}
        onChangeMobileView={setMobileView}
      />

      {selectedEntry ? (
        /* 2단계: Master-Detail (좌측 공고 리스트 + 우측 공고 상세 패널 & 단일 기업 미니 지도) */
        <div className="grid grid-cols-1 gap-5 lg:grid-cols-[390px_minmax(0,1fr)] lg:items-start xl:grid-cols-[420px_minmax(0,1fr)]">
          <div>
            <div className="overflow-hidden rounded-2xl border border-gray-200/80 bg-white shadow-sm">
              <div className="border-b border-gray-100 bg-gray-50/70 px-4 py-3.5 sm:px-5">
                <button
                  type="button"
                  onClick={() => selectCompany(null, { restoreScroll: true })}
                  className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 hover:text-indigo-800"
                >
                  <ArrowLeft className="h-3.5 w-3.5" />
                  <span>전체 기업 목록</span>
                </button>

                <div className="mt-2 flex flex-wrap items-center justify-between gap-2">
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <h2 className="text-base font-bold text-gray-900">
                        {selectedEntry.company.nameKo}
                      </h2>
                      {selectedEntry.company.nameEn !== selectedEntry.company.nameKo && (
                        <span className="text-xs text-gray-400">
                          {selectedEntry.company.nameEn}
                        </span>
                      )}
                      <span className="rounded-full bg-indigo-50 px-2 py-0.5 text-[11px] font-bold tabular-nums text-indigo-700">
                        {selectedEntry.jobs.length}건
                      </span>
                    </div>
                    <button
                      type="button"
                      onClick={scrollToMiniMap}
                      className="mt-0.5 inline-flex items-center gap-1 text-left text-xs text-gray-500 transition-colors hover:text-indigo-600"
                    >
                      <MapPin className="h-3 w-3 shrink-0" />
                      <span className="truncate">{selectedEntry.company.officeAddress}</span>
                    </button>
                  </div>

                  <a
                    href={selectedEntry.company.careersUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="inline-flex items-center gap-1 rounded-lg border border-gray-200 bg-white px-2.5 py-1.5 text-xs font-semibold text-gray-700 transition-colors hover:border-indigo-200 hover:text-indigo-600"
                  >
                    <span>채용 페이지</span>
                    <ExternalLink className="h-3 w-3" />
                  </a>
                </div>
              </div>

              <ul className="divide-y divide-gray-100">
                {selectedEntry.jobs.map((job) => {
                  const isActive = activeJob?.id === job.id;
                  return (
                    <li
                      key={job.id}
                      onClick={() => selectJob(job, true)}
                      className={`group cursor-pointer px-4 py-3.5 transition-colors sm:px-5 ${
                        isActive
                          ? 'lg:border-l-[3px] lg:border-l-indigo-600 lg:bg-indigo-50/50'
                          : 'hover:bg-indigo-50/30'
                      }`}
                    >
                      <div className="flex items-start justify-between gap-3">
                        <div className="min-w-0 flex-1">
                          <div className="flex flex-wrap items-center gap-1.5 text-xs">
                            <span className="rounded-full bg-indigo-50 px-2 py-0.5 text-[11px] font-semibold text-indigo-700">
                              {job.jobFamily}
                            </span>
                            {job.careerLabel ? (
                              <span className="rounded-full bg-emerald-50 px-2 py-0.5 text-[11px] font-semibold text-emerald-700">
                                {job.careerLabel}
                              </span>
                            ) : job.problemKo ? (
                              <span className="rounded-full bg-gray-100 px-2 py-0.5 text-[11px] font-medium text-gray-500">
                                경력 미기재
                              </span>
                            ) : null}
                          </div>

                          <button
                            type="button"
                            onClick={(e) => {
                              e.stopPropagation();
                              selectJob(job, true);
                            }}
                            className={`mt-1 block break-keep text-left text-sm font-bold leading-snug transition-colors sm:text-[15px] ${
                              isActive
                                ? 'text-gray-900 lg:text-indigo-700'
                                : 'text-gray-900 group-hover:text-indigo-600'
                            }`}
                          >
                            {job.title}
                          </button>

                          {job.problemKo && (
                            <p className="mt-1 line-clamp-1 break-keep text-xs leading-relaxed text-gray-500">
                              {job.problemKo}
                            </p>
                          )}
                        </div>

                        <ChevronRight
                          className={`mt-1 h-4 w-4 shrink-0 transition-colors ${
                            isActive
                              ? 'text-gray-300 lg:text-indigo-600'
                              : 'text-gray-300 group-hover:text-indigo-500'
                          }`}
                        />
                      </div>
                    </li>
                  );
                })}
              </ul>
            </div>

            {/* 모바일: 공고 목록 아래에 기업 실적 및 오피스 미니 지도 표시 */}
            <div className="mt-4 space-y-4 lg:hidden">
              {selectedEntry.company.financials && (
                <CompanyFinancialsCard
                  companyName={selectedEntry.company.nameKo}
                  financials={selectedEntry.company.financials}
                />
              )}
              <KakaoCompanyMiniMap company={selectedEntry.company} />
            </div>
          </div>

          {/* PC: 우측 고정 공고 상세 패널 + 기업 실적 + 하단 단일 기업 미니 지도 */}
          <aside className="hidden space-y-4 lg:sticky lg:top-24 lg:block">
            {activeJob && (
              <div className="rounded-2xl border border-gray-200/80 bg-white p-6 shadow-sm">
                <JobDetailContent job={activeJob} showHeaderCta />
              </div>
            )}

            {selectedEntry.company.financials && (
              <CompanyFinancialsCard
                companyName={selectedEntry.company.nameKo}
                financials={selectedEntry.company.financials}
              />
            )}

            <div id="company-office-mini-map">
              <KakaoCompanyMiniMap company={selectedEntry.company} />
            </div>
          </aside>
        </div>
      ) : (
        /* 1단계: 좌측 기업 목록 + 우측 대형 고정 오피스 지도 */
        <div className="grid grid-cols-1 gap-5 lg:grid-cols-[440px_minmax(0,1fr)] lg:items-start xl:grid-cols-[460px_minmax(0,1fr)]">
          <div className={mobileView === 'map' ? 'hidden lg:block' : 'block'}>
            {companyEntries.length === 0 ? (
              <div className="rounded-2xl border border-gray-200/80 bg-white px-6 py-16 text-center shadow-sm">
                <Briefcase className="mx-auto h-8 w-8 text-gray-300" />
                <p className="mt-3 text-sm font-semibold text-gray-800">
                  조건에 맞는 채용 기업이 없습니다
                </p>
                <p className="mt-1 text-xs text-gray-500">
                  필터를 초기화하거나 다른 직군·지역을 선택해 보세요.
                </p>
              </div>
            ) : (
              <ul className="divide-y divide-gray-100 overflow-hidden rounded-2xl border border-gray-200/80 bg-white shadow-sm">
                {companyEntries.map(({ company, families }) => (
                  <li key={company.slug}>
                    <button
                      type="button"
                      onClick={() => selectCompany(company.slug)}
                      onMouseEnter={() => setHoveredCompany(company.slug)}
                      onMouseLeave={() =>
                        setHoveredCompany((prev) => (prev === company.slug ? null : prev))
                      }
                      className="group flex w-full items-center justify-between gap-3 px-4 py-3.5 text-left transition-colors hover:bg-indigo-50/30 sm:px-5"
                    >
                      <div className="min-w-0 flex-1">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="text-[15px] font-bold text-gray-900 transition-colors group-hover:text-indigo-600">
                            {company.nameKo}
                          </span>
                          <span className="inline-flex items-center gap-0.5 text-xs text-gray-400">
                            <MapPin className="h-3 w-3" />
                            {company.officeRegion}
                          </span>
                        </div>

                        <div className="mt-2 flex flex-wrap items-center gap-1.5">
                          {families.map((family) => (
                            <span
                              key={family}
                              className="rounded-md bg-slate-100 px-2 py-0.5 text-[11px] font-medium text-slate-600"
                            >
                              {family}
                            </span>
                          ))}
                        </div>
                      </div>

                      <div className="flex shrink-0 items-center gap-1.5">
                        <span className="rounded-full bg-indigo-50 px-2.5 py-0.5 text-xs font-bold tabular-nums text-indigo-700">
                          {company.openCount}건
                        </span>
                        <ChevronRight className="h-4 w-4 text-gray-300 transition-colors group-hover:text-indigo-600" />
                      </div>
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </div>

          <aside
            className={
              mobileView === 'list' ? 'hidden lg:sticky lg:top-24 lg:block' : 'lg:sticky lg:top-24'
            }
          >
            <KakaoJobsMap
              companies={mapCompanies}
              selectedCompany={selectedCompany}
              hoveredCompany={hoveredCompany}
              selectedRegions={selectedRegions}
              onSelectCompany={(slug) => {
                selectCompany(slug);
                if (slug) setMobileView('list');
              }}
              onToggleRegion={handleToggleRegion}
            />
          </aside>
        </div>
      )}

      {/* 모바일 전용 공고 상세 모달 */}
      {mobileModalJob && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="job-jd-modal-title"
          onClick={() => setMobileModalJob(null)}
          className="fixed inset-0 z-50 flex items-center justify-center bg-gray-900/45 p-4 backdrop-blur-[2px] lg:hidden"
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="max-h-[85vh] w-full max-w-xl overflow-y-auto rounded-2xl border border-gray-200/80 bg-white p-5 shadow-2xl sm:p-6"
          >
            <JobDetailContent job={mobileModalJob} onClose={() => setMobileModalJob(null)} />
          </div>
        </div>
      )}
    </div>
  );
}
