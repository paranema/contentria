'use client';

import { useMemo, useState } from 'react';
import { Briefcase, ExternalLink, List, Map as MapIcon, MapPin, Search, X } from 'lucide-react';
import type { TechJobsPage } from '../types';
import KakaoJobsMap from './KakaoJobsMap';

interface JobsExplorerProps {
  initialData: TechJobsPage;
  initialView?: 'list' | 'map';
  initialRegion?: string | null;
  initialFamily?: string | null;
  initialTech?: string | null;
  initialCompany?: string | null;
}

/**
 * `/jobs` 페이지의 직군·지역·기술 스택·회사 필터, 공고 목록 및 카카오맵 지도 뷰를 통합 관리합니다.
 */
export default function JobsExplorer({
  initialData,
  initialView = 'list',
  initialRegion = null,
  initialFamily = null,
  initialTech = null,
  initialCompany = null,
}: JobsExplorerProps) {
  const [mobileView, setMobileView] = useState<'list' | 'map'>(initialView);
  const [selectedRegion, setSelectedRegion] = useState<string | null>(initialRegion);
  const [selectedFamily, setSelectedFamily] = useState<string | null>(initialFamily);
  const [selectedTech, setSelectedTech] = useState<string | null>(initialTech);
  const [selectedCompany, setSelectedCompany] = useState<string | null>(initialCompany);
  const [searchQuery, setSearchQuery] = useState('');

  const filteredItems = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return initialData.items.filter((item) => {
      if (selectedRegion && item.officeRegion !== selectedRegion) return false;
      if (selectedFamily && item.jobFamily !== selectedFamily) return false;
      if (selectedCompany && item.companySlug !== selectedCompany) return false;
      if (
        selectedTech &&
        !item.techTags.some((t) => t.toLowerCase() === selectedTech.toLowerCase())
      ) {
        return false;
      }
      if (q) {
        const hay =
          `${item.title} ${item.companyNameKo} ${item.companyNameEn} ${item.department} ${item.techTags.join(' ')}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });
  }, [
    initialData.items,
    searchQuery,
    selectedCompany,
    selectedFamily,
    selectedRegion,
    selectedTech,
  ]);

  const activeFilterCount = [
    selectedRegion,
    selectedFamily,
    selectedTech,
    selectedCompany,
    searchQuery.trim() || null,
  ].filter(Boolean).length;

  const resetFilters = () => {
    setSelectedRegion(null);
    setSelectedFamily(null);
    setSelectedTech(null);
    setSelectedCompany(null);
    setSearchQuery('');
  };

  const selectedCompanyInfo = selectedCompany
    ? initialData.companies.find((c) => c.slug === selectedCompany)
    : null;

  return (
    <div>
      {/* 검색 + 모바일 목록/지도 전환 */}
      <div className="mb-4 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="relative flex-1 sm:max-w-md">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-gray-400" />
          <input
            type="search"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="회사명, 포지션, 기술 스택 검색 (예: 당근, Kotlin, AI)"
            className="w-full rounded-xl border border-gray-200 bg-white py-2 pl-9 pr-3 text-sm text-gray-900 placeholder:text-gray-400 focus:border-indigo-400 focus:outline-none focus:ring-2 focus:ring-indigo-500/15"
          />
        </div>

        <div className="flex items-center justify-between gap-2 sm:justify-end">
          <span className="text-xs font-medium text-gray-500">
            검색 결과{' '}
            <strong className="font-bold tabular-nums text-gray-900">
              {filteredItems.length.toLocaleString()}
            </strong>
            건
          </span>

          {activeFilterCount > 0 && (
            <button
              type="button"
              onClick={resetFilters}
              className="inline-flex items-center gap-1 rounded-lg border border-gray-200 bg-white px-2.5 py-1.5 text-xs font-medium text-gray-600 hover:bg-gray-50"
            >
              <X className="h-3.5 w-3.5" />
              <span>필터 초기화</span>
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

      {/* 직군 필터 */}
      {initialData.families.length > 0 && (
        <div className="mb-2.5 flex flex-wrap items-center gap-1.5">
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
      )}

      {/* 지역 + 인기 기술 스택 칩 */}
      <div className="mb-5 flex flex-wrap items-center gap-1.5">
        {initialData.regions.map((region) => (
          <button
            key={region}
            type="button"
            onClick={() => setSelectedRegion(selectedRegion === region ? null : region)}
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

        {initialData.topTechTags.slice(0, 8).map((item) => (
          <button
            key={item.tag}
            type="button"
            onClick={() => setSelectedTech(selectedTech === item.tag ? null : item.tag)}
            className={`inline-flex items-center gap-1 rounded-md px-2 py-0.5 text-[11px] font-medium transition-colors ${
              selectedTech === item.tag
                ? 'bg-indigo-600 text-white'
                : 'bg-indigo-50/70 text-indigo-700 hover:bg-indigo-100'
            }`}
          >
            <span>#{item.tag}</span>
            <span className="tabular-nums opacity-75">{item.count}</span>
          </button>
        ))}
      </div>

      {selectedCompanyInfo && (
        <div className="mb-4 flex items-center justify-between rounded-xl border border-indigo-200 bg-indigo-50/50 px-4 py-2.5 text-xs">
          <div>
            <span className="font-bold text-indigo-900">{selectedCompanyInfo.nameKo}</span>
            <span className="ml-2 text-indigo-700">{selectedCompanyInfo.officeAddress}</span>
          </div>
          <button
            type="button"
            onClick={() => setSelectedCompany(null)}
            className="font-semibold text-indigo-600 hover:text-indigo-800"
          >
            전체 회사 보기
          </button>
        </div>
      )}

      {/* 본문: PC는 좌측 목록 + 우측 고정 카카오맵, 모바일은 탭 전환 */}
      <div className="grid grid-cols-1 gap-5 lg:grid-cols-[minmax(0,1fr)_440px] lg:items-start">
        <div className={mobileView === 'map' ? 'hidden lg:block' : 'block'}>
          {filteredItems.length === 0 ? (
            <div className="rounded-2xl border border-gray-200/80 bg-white px-6 py-16 text-center shadow-sm">
              <Briefcase className="mx-auto h-8 w-8 text-gray-300" />
              <p className="mt-3 text-sm font-semibold text-gray-800">
                조건에 맞는 채용 공고가 없습니다
              </p>
              <p className="mt-1 text-xs text-gray-500">
                필터를 초기화하거나 다른 직군·지역을 선택해 보세요.
              </p>
            </div>
          ) : (
            <ul className="divide-y divide-gray-100 overflow-hidden rounded-2xl border border-gray-200/80 bg-white shadow-sm">
              {filteredItems.map((job) => (
                <li
                  key={job.id}
                  className="px-4 py-3.5 transition-colors hover:bg-gray-50/70 sm:px-5"
                >
                  <div className="flex items-start justify-between gap-3">
                    <div className="min-w-0 flex-1">
                      <div className="flex flex-wrap items-center gap-1.5 text-xs">
                        <button
                          type="button"
                          onClick={() =>
                            setSelectedCompany(
                              selectedCompany === job.companySlug ? null : job.companySlug
                            )
                          }
                          className="font-bold text-gray-900 hover:text-indigo-600"
                        >
                          {job.companyNameKo}
                        </button>
                        <span className="rounded-full bg-indigo-50 px-2 py-0.5 text-[11px] font-semibold text-indigo-700">
                          {job.jobFamily}
                        </span>
                        <span className="inline-flex items-center gap-0.5 text-gray-400">
                          <MapPin className="h-3 w-3" />
                          {job.officeRegion}
                        </span>
                        {job.department && (
                          <span className="hidden truncate text-gray-400 sm:inline">
                            · {job.department}
                          </span>
                        )}
                      </div>

                      <a
                        href={job.applyUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="mt-1 block break-keep text-sm font-bold leading-snug text-gray-900 transition-colors hover:text-indigo-600 sm:text-[15px]"
                      >
                        {job.title}
                      </a>

                      {job.techTags.length > 0 && (
                        <div className="mt-2 flex flex-wrap items-center gap-1.5">
                          {job.techTags.map((tag) => (
                            <span
                              key={tag}
                              className="rounded-md bg-slate-100/80 px-2 py-0.5 text-[11px] font-medium text-slate-600"
                            >
                              #{tag}
                            </span>
                          ))}
                        </div>
                      )}
                    </div>

                    <a
                      href={job.applyUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex shrink-0 items-center gap-1 text-xs font-medium text-gray-400 transition-colors hover:text-indigo-600"
                    >
                      <span>원문</span>
                      <ExternalLink className="h-3 w-3" />
                    </a>
                  </div>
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
            companies={initialData.companies}
            selectedCompany={selectedCompany}
            selectedRegion={selectedRegion}
            onSelectCompany={(slug) => {
              setSelectedCompany(slug);
              if (slug) setMobileView('list');
            }}
            onSelectRegion={(region) => {
              setSelectedRegion(region);
            }}
          />
        </aside>
      </div>
    </div>
  );
}
