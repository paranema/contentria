'use client';

import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowLeft,
  Briefcase,
  ChevronRight,
  ExternalLink,
  List,
  Map as MapIcon,
  MapPin,
  Sparkles,
  X,
} from 'lucide-react';
import type { JobCompanySummary, TechJobItem, TechJobsPage } from '../types';
import KakaoJobsMap from './KakaoJobsMap';

interface JobsExplorerProps {
  initialData: TechJobsPage;
  initialView?: 'list' | 'map';
  initialRegion?: string | null;
  initialFamily?: string | null;
  initialCompany?: string | null;
}

const FAMILY_ORDER = [
  '백엔드',
  '인프라',
  '프론트엔드',
  'AI',
  '데이터',
  '모바일',
  '보안',
  '엔지니어링',
  'QA',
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

/**
 * `/jobs` 페이지의 2단계 탐색(기업 목록 -> 기업별 세부 공고) 및 카카오맵 지도 뷰를 통합 관리합니다.
 */
export default function JobsExplorer({
  initialData,
  initialView = 'list',
  initialRegion = null,
  initialFamily = null,
  initialCompany = null,
}: JobsExplorerProps) {
  const [mobileView, setMobileView] = useState<'list' | 'map'>(initialView);
  const [selectedRegion, setSelectedRegion] = useState<string | null>(initialRegion);
  const [selectedFamily, setSelectedFamily] = useState<string | null>(initialFamily);
  const [selectedCareer, setSelectedCareer] = useState<string | null>(null);
  const [selectedCompany, setSelectedCompany] = useState<string | null>(initialCompany);
  const [selectedJob, setSelectedJob] = useState<TechJobItem | null>(null);
  const listScrollYRef = useRef<number | null>(null);
  const shouldRestoreScrollRef = useRef(false);
  const prevSelectedCompanyRef = useRef<string | null>(initialCompany);

  const selectCompany = useCallback(
    (slug: string | null, options?: { restoreScroll?: boolean }) => {
      if (slug !== null) {
        if (prevSelectedCompanyRef.current === null && typeof window !== 'undefined') {
          listScrollYRef.current = window.scrollY;
        }
        shouldRestoreScrollRef.current = false;
      } else {
        shouldRestoreScrollRef.current = Boolean(options?.restoreScroll);
      }
      setSelectedCompany(slug);
    },
    []
  );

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
    if (!selectedJob) return;
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setSelectedJob(null);
      }
    };
    const originalOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    window.addEventListener('keydown', handleKeyDown);
    return () => {
      document.body.style.overflow = originalOverflow;
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, [selectedJob]);

  const availableCareers = useMemo(() => {
    const present = new Set(initialData.items.map((item) => item.careerLevel).filter(Boolean));
    return CAREER_ORDER.filter((level) => present.has(level));
  }, [initialData.items]);

  const filteredByFacet = useMemo(() => {
    return initialData.items.filter((item) => {
      if (selectedRegion && item.officeRegion !== selectedRegion) return false;
      if (selectedFamily && item.jobFamily !== selectedFamily) return false;
      if (selectedCareer && item.careerLevel !== selectedCareer) return false;
      return true;
    });
  }, [initialData.items, selectedCareer, selectedFamily, selectedRegion]);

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

    const entries: CompanyEntry[] = [];
    for (const company of initialData.companies) {
      const jobs = jobsBySlug.get(company.slug);
      if (!jobs || jobs.length === 0) continue;
      entries.push({
        company: { ...company, openCount: jobs.length },
        jobs,
        families: sortFamilies(jobs.map((j) => j.jobFamily)),
      });
    }
    return entries.sort((a, b) => b.jobs.length - a.jobs.length);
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

  const activeFilterCount = [selectedRegion, selectedFamily, selectedCareer].filter(Boolean).length;

  const resetFilters = () => {
    setSelectedRegion(null);
    setSelectedFamily(null);
    setSelectedCareer(null);
    selectCompany(null);
  };

  return (
    <div>
      {/* 직군 필터 + 요약/모바일 전환 */}
      <div className="mb-2.5 flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap items-center gap-1.5">
          <button
            type="button"
            onClick={() => setSelectedFamily(null)}
            className={`rounded-full px-3 py-1 text-xs font-semibold transition-colors ${
              selectedFamily === null
                ? 'bg-gray-900 text-white'
                : 'border border-gray-200 bg-white text-gray-600 hover:border-gray-300'
            }`}
          >
            전체 직군
          </button>
          {initialData.families.map((family) => (
            <button
              key={family}
              type="button"
              onClick={() => setSelectedFamily(selectedFamily === family ? null : family)}
              className={`rounded-full px-3 py-1 text-xs font-medium transition-colors ${
                selectedFamily === family
                  ? 'bg-indigo-600 text-white'
                  : 'border border-gray-200 bg-white text-gray-600 hover:border-indigo-200 hover:text-indigo-600'
              }`}
            >
              {family}
            </button>
          ))}
        </div>

        <div className="flex items-center gap-2">
          <span className="text-xs font-medium text-gray-500">
            기업{' '}
            <strong className="font-bold tabular-nums text-gray-900">
              {companyEntries.length}
            </strong>
            곳 · 공고{' '}
            <strong className="font-bold tabular-nums text-gray-900">
              {filteredByFacet.length.toLocaleString()}
            </strong>
            건
          </span>

          {activeFilterCount > 0 && (
            <button
              type="button"
              onClick={resetFilters}
              className="inline-flex items-center gap-1 rounded-lg border border-gray-200 bg-white px-2.5 py-1 text-xs font-medium text-gray-600 hover:bg-gray-50"
            >
              <X className="h-3.5 w-3.5" />
              <span>초기화</span>
            </button>
          )}

          <div
            role="tablist"
            aria-label="보기 전환"
            className="inline-flex rounded-xl bg-gray-100 p-1 lg:hidden"
          >
            <button
              type="button"
              role="tab"
              aria-selected={mobileView === 'list'}
              onClick={() => setMobileView('list')}
              className={`inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-xs font-semibold ${
                mobileView === 'list' ? 'shadow-xs bg-white text-indigo-600' : 'text-gray-600'
              }`}
            >
              <List className="h-3.5 w-3.5" />
              <span>목록</span>
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={mobileView === 'map'}
              onClick={() => setMobileView('map')}
              className={`inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-xs font-semibold ${
                mobileView === 'map' ? 'shadow-xs bg-white text-indigo-600' : 'text-gray-600'
              }`}
            >
              <MapIcon className="h-3.5 w-3.5" />
              <span>지도</span>
            </button>
          </div>
        </div>
      </div>

      {/* 지역 + 경력 필터 */}
      {(initialData.regions.length > 0 || availableCareers.length > 0) && (
        <div className="mb-5 flex flex-wrap items-center gap-1.5">
          {initialData.regions.map((region) => (
            <button
              key={region}
              type="button"
              onClick={() => {
                setSelectedRegion(selectedRegion === region ? null : region);
                selectCompany(null);
              }}
              className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-[11px] font-medium transition-colors ${
                selectedRegion === region
                  ? 'bg-slate-800 text-white'
                  : 'border border-gray-200/80 bg-white text-gray-600 hover:border-slate-300'
              }`}
            >
              <MapPin className="h-3 w-3" />
              <span>{region}</span>
            </button>
          ))}

          {initialData.regions.length > 0 && availableCareers.length > 0 && (
            <span className="mx-1 hidden h-3.5 w-px bg-gray-200 sm:inline-block" aria-hidden />
          )}

          {availableCareers.map((career) => (
            <button
              key={career}
              type="button"
              onClick={() => setSelectedCareer(selectedCareer === career ? null : career)}
              className={`rounded-full px-2.5 py-0.5 text-[11px] font-medium transition-colors ${
                selectedCareer === career
                  ? 'bg-emerald-600 text-white'
                  : 'border border-emerald-200/80 bg-emerald-50/50 text-emerald-700 hover:border-emerald-300'
              }`}
            >
              {career}
            </button>
          ))}
        </div>
      )}

      {/* 본문: PC는 좌측 2단계 목록(440~460px) + 우측 확장된 고정 카카오맵, 모바일은 탭 전환 */}
      <div className="grid grid-cols-1 gap-5 lg:grid-cols-[440px_minmax(0,1fr)] lg:items-start xl:grid-cols-[460px_minmax(0,1fr)]">
        <div className={mobileView === 'map' ? 'hidden lg:block' : 'block'}>
          {selectedEntry ? (
            /* 2단계: 선택한 기업의 세부 공고 목록 */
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
                  <div>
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
                    <p className="mt-0.5 inline-flex items-center gap-1 text-xs text-gray-500">
                      <MapPin className="h-3 w-3 shrink-0" />
                      <span>{selectedEntry.company.officeAddress}</span>
                    </p>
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
                {selectedEntry.jobs.map((job) => (
                  <li
                    key={job.id}
                    onClick={() => setSelectedJob(job)}
                    className="group cursor-pointer px-4 py-3.5 transition-colors hover:bg-indigo-50/30 sm:px-5"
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
                            setSelectedJob(job);
                          }}
                          className="mt-1 block break-keep text-left text-sm font-bold leading-snug text-gray-900 transition-colors group-hover:text-indigo-600 sm:text-[15px]"
                        >
                          {job.title}
                        </button>

                        {job.problemKo && (
                          <p className="mt-1 line-clamp-1 break-keep text-xs leading-relaxed text-gray-500">
                            {job.problemKo}
                          </p>
                        )}
                      </div>

                      <a
                        href={job.applyUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        onClick={(e) => e.stopPropagation()}
                        className="inline-flex shrink-0 items-center gap-1 text-xs font-medium text-gray-400 transition-colors hover:text-indigo-600"
                      >
                        <span>원문</span>
                        <ExternalLink className="h-3 w-3" />
                      </a>
                    </div>
                  </li>
                ))}
              </ul>
            </div>
          ) : companyEntries.length === 0 ? (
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
            /* 1단계: 기업 목록 + 보유 직군 태그 */
            <ul className="divide-y divide-gray-100 overflow-hidden rounded-2xl border border-gray-200/80 bg-white shadow-sm">
              {companyEntries.map(({ company, families }) => (
                <li key={company.slug}>
                  <button
                    type="button"
                    onClick={() => selectCompany(company.slug)}
                    className="group flex w-full items-center justify-between gap-3 px-4 py-3.5 text-left transition-colors hover:bg-indigo-50/30 sm:px-5"
                  >
                    <div className="min-w-0 flex-1">
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="text-[15px] font-bold text-gray-900 transition-colors group-hover:text-indigo-600">
                          {company.nameKo}
                        </span>
                        {company.nameEn !== company.nameKo && (
                          <span className="text-xs text-gray-400">{company.nameEn}</span>
                        )}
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
            selectedRegion={selectedRegion}
            onSelectCompany={(slug) => {
              selectCompany(slug);
              if (slug) setMobileView('list');
            }}
            onSelectRegion={(region) => {
              setSelectedRegion(region);
              selectCompany(null);
            }}
          />
        </aside>
      </div>

      {selectedJob && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="job-jd-modal-title"
          onClick={() => setSelectedJob(null)}
          className="fixed inset-0 z-50 flex items-center justify-center bg-gray-900/45 p-4 backdrop-blur-[2px]"
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="max-h-[85vh] w-full max-w-xl overflow-y-auto rounded-2xl border border-gray-200/80 bg-white p-5 shadow-2xl sm:p-6"
          >
            <div className="flex items-start justify-between gap-3 border-b border-gray-100 pb-4">
              <div className="min-w-0">
                <div className="flex flex-wrap items-center gap-1.5 text-xs">
                  <span className="font-bold text-gray-900">{selectedJob.companyNameKo}</span>
                  <span className="rounded-full bg-indigo-50 px-2 py-0.5 text-[11px] font-semibold text-indigo-700">
                    {selectedJob.jobFamily}
                  </span>
                  {selectedJob.careerLabel ? (
                    <span className="rounded-full bg-emerald-50 px-2 py-0.5 text-[11px] font-semibold text-emerald-700">
                      {selectedJob.careerLabel}
                    </span>
                  ) : selectedJob.problemKo ? (
                    <span className="rounded-full bg-gray-100 px-2 py-0.5 text-[11px] font-medium text-gray-500">
                      경력 미기재
                    </span>
                  ) : null}
                  <span className="inline-flex items-center gap-0.5 text-gray-400">
                    <MapPin className="h-3 w-3" />
                    {selectedJob.officeRegion}
                  </span>
                </div>
                <h2
                  id="job-jd-modal-title"
                  className="mt-1.5 break-keep text-base font-extrabold leading-snug text-gray-900 sm:text-lg"
                >
                  {selectedJob.title}
                </h2>
              </div>

              <button
                type="button"
                onClick={() => setSelectedJob(null)}
                aria-label="닫기"
                className="rounded-lg p-1.5 text-gray-400 transition-colors hover:bg-gray-100 hover:text-gray-700"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <div className="mt-4 space-y-4">
              {selectedJob.problemKo ? (
                <>
                  <section>
                    <h3 className="text-xs font-bold text-gray-900">해결하는 문제</h3>
                    <p className="mt-1.5 break-keep text-sm leading-relaxed text-gray-700">
                      {selectedJob.problemKo}
                    </p>
                  </section>

                  {selectedJob.roleKo && (
                    <section>
                      <h3 className="text-xs font-bold text-gray-900">주요 역할</h3>
                      <p className="mt-1.5 break-keep text-sm leading-relaxed text-gray-700">
                        {selectedJob.roleKo}
                      </p>
                    </section>
                  )}

                  {selectedJob.expectations && selectedJob.expectations.length > 0 && (
                    <section>
                      <h3 className="text-xs font-bold text-gray-900">기대하는 경험</h3>
                      <ul className="mt-1.5 space-y-1.5">
                        {selectedJob.expectations.map((item) => (
                          <li
                            key={item}
                            className="flex items-start gap-2 break-keep text-sm leading-relaxed text-gray-700"
                          >
                            <span className="mt-2 h-1 w-1 shrink-0 rounded-full bg-indigo-500" />
                            <span>{item}</span>
                          </li>
                        ))}
                      </ul>
                    </section>
                  )}

                  {selectedJob.blogTopicKo && (
                    <section>
                      <h3 className="text-xs font-bold text-gray-900">추천 블로그 글 주제</h3>
                      <p className="mt-1.5 break-keep text-sm leading-relaxed text-gray-700">
                        {selectedJob.blogTopicKo}
                      </p>
                    </section>
                  )}
                </>
              ) : (
                <div className="rounded-xl bg-gray-50 px-4 py-5 text-center">
                  <Sparkles className="mx-auto h-5 w-5 text-gray-400" />
                  <p className="mt-2 text-sm font-semibold text-gray-800">
                    JD AI 분석이 아직 준비 중입니다
                  </p>
                  <p className="mt-1 break-keep text-xs leading-relaxed text-gray-500">
                    매일 배치에서 순차적으로 자동 분석됩니다. 아래 버튼으로 공식 채용 페이지의
                    원문을 바로 확인하실 수 있습니다.
                  </p>
                </div>
              )}
            </div>

            <div className="mt-5 flex items-center justify-end gap-2 border-t border-gray-100 pt-4">
              <button
                type="button"
                onClick={() => setSelectedJob(null)}
                className="rounded-lg border border-gray-200 px-3.5 py-2 text-xs font-semibold text-gray-600 transition-colors hover:bg-gray-50"
              >
                닫기
              </button>
              <a
                href={selectedJob.applyUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 px-4 py-2 text-xs font-semibold text-white transition-colors hover:bg-indigo-700"
              >
                <span>공식 채용 페이지에서 보기</span>
                <ExternalLink className="h-3.5 w-3.5" />
              </a>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
