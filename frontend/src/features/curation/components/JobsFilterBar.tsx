'use client';

import { useEffect, useMemo, useRef, useState } from 'react';
import {
  Briefcase,
  Check,
  ChevronDown,
  List,
  Map as MapIcon,
  MapPin,
  RotateCcw,
  X,
} from 'lucide-react';

const SEOUL_REGIONS = new Set([
  '강남',
  '서초',
  '잠실',
  '용산',
  '성수',
  '을지로',
  '구로',
  '여의도',
  '마포',
  '종로',
  '선릉',
  '역삼',
  '삼성',
  '신사',
  '압구정',
  '광화문',
  '상암',
  '가산',
  '마곡',
  '서울',
]);

const GYEONGGI_REGIONS = new Set([
  '판교',
  '분당',
  '수원',
  '용인',
  '성남',
  '광교',
  '일산',
  '고양',
  '안양',
  '과천',
  '하남',
  '경기',
]);

const GROUP_ORDER = ['서울', '경기', '원격', '기타'] as const;
type RegionGroupName = (typeof GROUP_ORDER)[number];

function classifyRegionGroup(region: string): RegionGroupName {
  if (region.includes('원격')) return '원격';
  if (SEOUL_REGIONS.has(region) || region.startsWith('서울')) return '서울';
  if (GYEONGGI_REGIONS.has(region) || region.startsWith('경기')) return '경기';
  return '기타';
}

interface RegionGroup {
  name: RegionGroupName;
  regions: string[];
}

interface JobsFilterBarProps {
  families: string[];
  regions: string[];
  careers: string[];
  selectedFamily: string | null;
  selectedRegions: string[];
  selectedCareers: string[];
  companyCount: number;
  jobCount: number;
  hasSelectedCompany: boolean;
  mobileView: 'list' | 'map';
  onSelectFamily: (family: string | null) => void;
  onChangeRegions: (regions: string[]) => void;
  onChangeCareers: (careers: string[]) => void;
  onResetFilters: () => void;
  onChangeMobileView: (view: 'list' | 'map') => void;
}

/**
 * 채용 페이지 상단 필터바입니다.
 * 1줄에는 가장 빈번히 쓰는 직군 칩을 1클릭으로 배치하고,
 * 2줄에는 시/도 -> 세부 권역 2단 계층 [지역] 드롭다운과 [경력] 드롭다운을 간결하게 구성합니다.
 */
export default function JobsFilterBar({
  families,
  regions,
  careers,
  selectedFamily,
  selectedRegions,
  selectedCareers,
  companyCount,
  jobCount,
  hasSelectedCompany,
  mobileView,
  onSelectFamily,
  onChangeRegions,
  onChangeCareers,
  onResetFilters,
  onChangeMobileView,
}: JobsFilterBarProps) {
  const [openMenu, setOpenMenu] = useState<'region' | 'career' | null>(null);
  const dropdownAreaRef = useRef<HTMLDivElement | null>(null);

  const regionGroups = useMemo<RegionGroup[]>(() => {
    const map = new Map<RegionGroupName, string[]>();
    for (const region of regions) {
      const group = classifyRegionGroup(region);
      const list = map.get(group);
      if (list) {
        list.push(region);
      } else {
        map.set(group, [region]);
      }
    }
    return GROUP_ORDER.filter((name) => (map.get(name)?.length ?? 0) > 0).map((name) => ({
      name,
      regions: map.get(name)!,
    }));
  }, [regions]);

  const [activeGroupName, setActiveGroupName] = useState<RegionGroupName>(
    () => regionGroups[0]?.name ?? '서울'
  );

  const activeGroup = useMemo(
    () => regionGroups.find((g) => g.name === activeGroupName) ?? regionGroups[0] ?? null,
    [activeGroupName, regionGroups]
  );

  useEffect(() => {
    if (!openMenu) return;
    const handlePointerDown = (event: MouseEvent) => {
      if (dropdownAreaRef.current && !dropdownAreaRef.current.contains(event.target as Node)) {
        setOpenMenu(null);
      }
    };
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setOpenMenu(null);
      }
    };
    document.addEventListener('mousedown', handlePointerDown);
    window.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('mousedown', handlePointerDown);
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, [openMenu]);

  const toggleRegion = (region: string) => {
    if (selectedRegions.includes(region)) {
      onChangeRegions(selectedRegions.filter((r) => r !== region));
    } else {
      onChangeRegions([...selectedRegions, region]);
    }
  };

  const toggleGroupAll = (group: RegionGroup) => {
    const allSelected = group.regions.every((r) => selectedRegions.includes(r));
    if (allSelected) {
      onChangeRegions(selectedRegions.filter((r) => !group.regions.includes(r)));
    } else {
      const merged = Array.from(new Set([...selectedRegions, ...group.regions]));
      onChangeRegions(merged);
    }
  };

  const toggleCareer = (career: string) => {
    if (selectedCareers.includes(career)) {
      onChangeCareers(selectedCareers.filter((c) => c !== career));
    } else {
      onChangeCareers([...selectedCareers, career]);
    }
  };

  const regionButtonLabel = useMemo(() => {
    if (selectedRegions.length === 0) return '지역';
    const matchingFullGroup = regionGroups.find(
      (g) =>
        g.regions.length === selectedRegions.length &&
        g.regions.every((r) => selectedRegions.includes(r))
    );
    if (matchingFullGroup) {
      return matchingFullGroup.regions.length > 1
        ? `지역 · ${matchingFullGroup.name} 전체`
        : `지역 · ${matchingFullGroup.regions[0]}`;
    }
    if (selectedRegions.length === 1) return `지역 · ${selectedRegions[0]}`;
    return `지역 · ${selectedRegions[0]} 외 ${selectedRegions.length - 1}`;
  }, [regionGroups, selectedRegions]);

  const careerButtonLabel = useMemo(() => {
    if (selectedCareers.length === 0) return '경력';
    if (selectedCareers.length === 1) return `경력 · ${selectedCareers[0]}`;
    return `경력 · ${selectedCareers[0]} 외 ${selectedCareers.length - 1}`;
  }, [selectedCareers]);

  const activeFilterCount =
    (selectedFamily ? 1 : 0) +
    (selectedRegions.length > 0 ? 1 : 0) +
    (selectedCareers.length > 0 ? 1 : 0);

  return (
    <div className="mb-5 space-y-3">
      {/* 1줄: 가장 자주 쓰는 직군 칩 (1클릭 전환) */}
      <div className="flex flex-wrap items-center gap-1.5">
        <button
          type="button"
          onClick={() => onSelectFamily(null)}
          className={`rounded-full px-3 py-1.5 text-xs font-semibold transition-colors ${
            selectedFamily === null
              ? 'bg-gray-900 text-white'
              : 'border border-gray-200 bg-white text-gray-600 hover:border-gray-300'
          }`}
        >
          전체 직군
        </button>
        {families.map((family) => (
          <button
            key={family}
            type="button"
            onClick={() => onSelectFamily(selectedFamily === family ? null : family)}
            className={`rounded-full px-3 py-1.5 text-xs font-medium transition-colors ${
              selectedFamily === family
                ? 'bg-indigo-600 text-white'
                : 'border border-gray-200 bg-white text-gray-600 hover:border-indigo-200 hover:text-indigo-600'
            }`}
          >
            {family}
          </button>
        ))}
      </div>

      {/* 2줄: [지역] 계층 드롭다운 + [경력] 드롭다운 + 요약/모바일 탭 */}
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div ref={dropdownAreaRef} className="flex flex-wrap items-center gap-2">
          {/* 지역 드롭다운 */}
          {regionGroups.length > 0 && (
            <div className="relative">
              <div
                className={`inline-flex items-center rounded-xl border text-xs font-semibold transition-colors ${
                  selectedRegions.length > 0
                    ? 'border-indigo-300 bg-indigo-50/70 text-indigo-700'
                    : openMenu === 'region'
                      ? 'border-gray-400 bg-white text-gray-900'
                      : 'border-gray-200 bg-white text-gray-700 hover:border-gray-300'
                }`}
              >
                <button
                  type="button"
                  aria-expanded={openMenu === 'region'}
                  onClick={() => setOpenMenu(openMenu === 'region' ? null : 'region')}
                  className="inline-flex items-center gap-1.5 py-1.5 pl-3 pr-2.5"
                >
                  <MapPin className="h-3.5 w-3.5" />
                  <span>{regionButtonLabel}</span>
                  <ChevronDown
                    className={`h-3.5 w-3.5 transition-transform ${
                      openMenu === 'region' ? 'rotate-180' : ''
                    }`}
                  />
                </button>
                {selectedRegions.length > 0 && (
                  <button
                    type="button"
                    aria-label="지역 필터 해제"
                    onClick={() => onChangeRegions([])}
                    className="mr-1.5 rounded-full p-0.5 text-indigo-500 transition-colors hover:bg-indigo-100 hover:text-indigo-700"
                  >
                    <X className="h-3 w-3" />
                  </button>
                )}
              </div>

              {openMenu === 'region' && activeGroup && (
                <div className="absolute left-0 top-full z-30 mt-2 w-[320px] overflow-hidden rounded-2xl border border-gray-200 bg-white shadow-xl sm:w-[360px]">
                  <div className="grid grid-cols-[104px_minmax(0,1fr)]">
                    {/* 좌측: 시/도 목록 */}
                    <div className="border-r border-gray-100 bg-gray-50/70 py-2">
                      {regionGroups.map((group) => {
                        const selectedInGroup = group.regions.filter((r) =>
                          selectedRegions.includes(r)
                        ).length;
                        const isActive = activeGroup.name === group.name;
                        return (
                          <button
                            key={group.name}
                            type="button"
                            onClick={() => setActiveGroupName(group.name)}
                            className={`flex w-full items-center justify-between px-3.5 py-2.5 text-left text-xs font-semibold transition-colors ${
                              isActive
                                ? 'bg-white text-indigo-600'
                                : 'text-gray-600 hover:bg-gray-100/70 hover:text-gray-900'
                            }`}
                          >
                            <span>{group.name}</span>
                            {selectedInGroup > 0 && (
                              <span className="rounded-full bg-indigo-100 px-1.5 py-0.5 text-[10px] font-bold tabular-nums text-indigo-700">
                                {selectedInGroup}
                              </span>
                            )}
                          </button>
                        );
                      })}
                    </div>

                    {/* 우측: 세부 권역 다중 선택 */}
                    <div className="p-3">
                      {activeGroup.regions.length > 1 && (
                        <button
                          type="button"
                          onClick={() => toggleGroupAll(activeGroup)}
                          className={`mb-2.5 flex w-full items-center justify-between rounded-xl border px-3 py-2 text-xs font-semibold transition-colors ${
                            activeGroup.regions.every((r) => selectedRegions.includes(r))
                              ? 'border-indigo-500 bg-indigo-50/70 text-indigo-700'
                              : 'border-gray-200 bg-white text-gray-700 hover:border-gray-300'
                          }`}
                        >
                          <span>{activeGroup.name} 전체</span>
                          {activeGroup.regions.every((r) => selectedRegions.includes(r)) && (
                            <Check className="h-3.5 w-3.5 text-indigo-600" />
                          )}
                        </button>
                      )}

                      <div className="flex flex-wrap gap-1.5">
                        {activeGroup.regions.map((region) => {
                          const isChecked = selectedRegions.includes(region);
                          return (
                            <button
                              key={region}
                              type="button"
                              onClick={() => toggleRegion(region)}
                              className={`inline-flex items-center gap-1 rounded-lg border px-2.5 py-1.5 text-xs font-medium transition-colors ${
                                isChecked
                                  ? 'border-indigo-500 bg-indigo-600 text-white'
                                  : 'border-gray-200 bg-white text-gray-700 hover:border-indigo-200 hover:text-indigo-600'
                              }`}
                            >
                              {isChecked && <Check className="h-3 w-3" />}
                              <span>{region}</span>
                            </button>
                          );
                        })}
                      </div>
                    </div>
                  </div>

                  <div className="flex items-center justify-between border-t border-gray-100 bg-gray-50/50 px-3.5 py-2">
                    <button
                      type="button"
                      onClick={() => onChangeRegions([])}
                      disabled={selectedRegions.length === 0}
                      className="text-xs font-medium text-gray-500 transition-colors hover:text-gray-800 disabled:opacity-40"
                    >
                      선택 초기화
                    </button>
                    <button
                      type="button"
                      onClick={() => setOpenMenu(null)}
                      className="rounded-lg bg-gray-900 px-3 py-1 text-xs font-semibold text-white transition-colors hover:bg-gray-800"
                    >
                      닫기
                    </button>
                  </div>
                </div>
              )}
            </div>
          )}

          {/* 경력 드롭다운 */}
          {careers.length > 0 && (
            <div className="relative">
              <div
                className={`inline-flex items-center rounded-xl border text-xs font-semibold transition-colors ${
                  selectedCareers.length > 0
                    ? 'border-indigo-300 bg-indigo-50/70 text-indigo-700'
                    : openMenu === 'career'
                      ? 'border-gray-400 bg-white text-gray-900'
                      : 'border-gray-200 bg-white text-gray-700 hover:border-gray-300'
                }`}
              >
                <button
                  type="button"
                  aria-expanded={openMenu === 'career'}
                  onClick={() => setOpenMenu(openMenu === 'career' ? null : 'career')}
                  className="inline-flex items-center gap-1.5 py-1.5 pl-3 pr-2.5"
                >
                  <Briefcase className="h-3.5 w-3.5" />
                  <span>{careerButtonLabel}</span>
                  <ChevronDown
                    className={`h-3.5 w-3.5 transition-transform ${
                      openMenu === 'career' ? 'rotate-180' : ''
                    }`}
                  />
                </button>
                {selectedCareers.length > 0 && (
                  <button
                    type="button"
                    aria-label="경력 필터 해제"
                    onClick={() => onChangeCareers([])}
                    className="mr-1.5 rounded-full p-0.5 text-indigo-500 transition-colors hover:bg-indigo-100 hover:text-indigo-700"
                  >
                    <X className="h-3 w-3" />
                  </button>
                )}
              </div>

              {openMenu === 'career' && (
                <div className="absolute left-0 top-full z-30 mt-2 w-52 overflow-hidden rounded-2xl border border-gray-200 bg-white shadow-xl">
                  <div className="p-2">
                    {careers.map((career) => {
                      const isChecked = selectedCareers.includes(career);
                      return (
                        <button
                          key={career}
                          type="button"
                          onClick={() => toggleCareer(career)}
                          className={`flex w-full items-center justify-between rounded-xl px-3 py-2 text-left text-xs font-medium transition-colors ${
                            isChecked
                              ? 'bg-indigo-50 font-semibold text-indigo-700'
                              : 'text-gray-700 hover:bg-gray-50'
                          }`}
                        >
                          <span>{career}</span>
                          {isChecked && <Check className="h-3.5 w-3.5 text-indigo-600" />}
                        </button>
                      );
                    })}
                  </div>
                  <div className="flex items-center justify-between border-t border-gray-100 bg-gray-50/50 px-3 py-2">
                    <button
                      type="button"
                      onClick={() => onChangeCareers([])}
                      disabled={selectedCareers.length === 0}
                      className="text-xs font-medium text-gray-500 transition-colors hover:text-gray-800 disabled:opacity-40"
                    >
                      초기화
                    </button>
                    <button
                      type="button"
                      onClick={() => setOpenMenu(null)}
                      className="rounded-lg bg-gray-900 px-2.5 py-1 text-xs font-semibold text-white transition-colors hover:bg-gray-800"
                    >
                      닫기
                    </button>
                  </div>
                </div>
              )}
            </div>
          )}

          {activeFilterCount > 0 && (
            <button
              type="button"
              onClick={() => {
                setOpenMenu(null);
                onResetFilters();
              }}
              className="inline-flex items-center gap-1 rounded-xl px-2.5 py-1.5 text-xs font-medium text-gray-500 transition-colors hover:bg-gray-100 hover:text-gray-800"
            >
              <RotateCcw className="h-3 w-3" />
              <span>초기화</span>
            </button>
          )}
        </div>

        <div className="flex items-center gap-2">
          <span className="text-xs font-medium text-gray-500">
            기업 <strong className="font-bold tabular-nums text-gray-900">{companyCount}</strong>곳
            · 공고{' '}
            <strong className="font-bold tabular-nums text-gray-900">
              {jobCount.toLocaleString()}
            </strong>
            건
          </span>

          {!hasSelectedCompany && (
            <div
              role="tablist"
              aria-label="보기 전환"
              className="inline-flex rounded-xl bg-gray-100 p-1 lg:hidden"
            >
              <button
                type="button"
                role="tab"
                aria-selected={mobileView === 'list'}
                onClick={() => onChangeMobileView('list')}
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
                onClick={() => onChangeMobileView('map')}
                className={`inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-xs font-semibold ${
                  mobileView === 'map' ? 'shadow-xs bg-white text-indigo-600' : 'text-gray-600'
                }`}
              >
                <MapIcon className="h-3.5 w-3.5" />
                <span>지도</span>
              </button>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
