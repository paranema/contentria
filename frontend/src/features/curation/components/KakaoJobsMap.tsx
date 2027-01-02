'use client';

import { useEffect, useMemo, useRef, useState } from 'react';
import { Building2, MapPin } from 'lucide-react';
import { usePublicConfig } from '@/shared/providers/PublicConfigProvider';
import type { JobCompanySummary } from '../types';

interface KakaoLatLng {
  getLat(): number;
  getLng(): number;
}

interface KakaoMapInstance {
  setCenter(latlng: KakaoLatLng): void;
  setLevel(level: number): void;
  panTo(latlng: KakaoLatLng): void;
  relayout(): void;
}

interface KakaoMarkerInstance {
  setMap(map: KakaoMapInstance | null): void;
}

interface KakaoCustomOverlayInstance {
  setMap(map: KakaoMapInstance | null): void;
  setZIndex?(zIndex: number): void;
}

interface KakaoClustererInstance {
  addMarkers(markers: KakaoMarkerInstance[]): void;
  clear(): void;
}

interface KakaoMapsNamespace {
  load(callback: () => void): void;
  LatLng: new (lat: number, lng: number) => KakaoLatLng;
  Map: new (
    container: HTMLElement,
    options: { center: KakaoLatLng; level: number }
  ) => KakaoMapInstance;
  Marker: new (options: { position: KakaoLatLng; title?: string }) => KakaoMarkerInstance;
  CustomOverlay: new (options: {
    position: KakaoLatLng;
    content: HTMLElement;
    yAnchor?: number;
    zIndex?: number;
  }) => KakaoCustomOverlayInstance;
  MarkerClusterer: new (options: {
    map: KakaoMapInstance;
    averageCenter?: boolean;
    minLevel?: number;
    styles?: Array<Record<string, string>>;
  }) => KakaoClustererInstance;
  event: {
    addListener(target: unknown, type: string, handler: () => void): void;
  };
}

declare global {
  interface Window {
    kakao?: {
      maps?: KakaoMapsNamespace;
    };
  }
}

interface KakaoJobsMapProps {
  companies: JobCompanySummary[];
  selectedCompany: string | null;
  hoveredCompany?: string | null;
  selectedRegions: string[];
  onSelectCompany: (slug: string | null) => void;
  onToggleRegion: (region: string) => void;
}

const DEFAULT_BADGE_CLASS =
  'rounded-full border border-gray-200 bg-white px-2.5 py-1 text-[11px] font-semibold text-gray-800 shadow-sm transition-colors hover:border-indigo-300 hover:text-indigo-600';
const ACTIVE_BADGE_CLASS =
  'rounded-full bg-indigo-600 px-2.5 py-1 text-[11px] font-bold text-white shadow-md ring-2 ring-white';
const HOVERED_BADGE_CLASS =
  'animate-job-marker-float rounded-full bg-indigo-600 px-2.5 py-1 text-[11px] font-bold text-white shadow-lg ring-2 ring-white';

let kakaoScriptPromise: Promise<void> | null = null;

export function loadKakaoMapsScript(appKey: string): Promise<void> {
  if (typeof window === 'undefined') return Promise.reject(new Error('SSR'));
  if (window.kakao?.maps) return Promise.resolve();
  if (kakaoScriptPromise) return kakaoScriptPromise;

  kakaoScriptPromise = new Promise<void>((resolve, reject) => {
    const script = document.createElement('script');
    script.src = `https://dapi.kakao.com/v2/maps/sdk.js?appkey=${encodeURIComponent(appKey)}&libraries=clusterer&autoload=false`;
    script.async = true;
    script.onload = () => {
      if (window.kakao?.maps) {
        window.kakao.maps.load(() => resolve());
      } else {
        reject(new Error('Kakao Maps SDK loaded without kakao.maps'));
      }
    };
    script.onerror = () => reject(new Error('Failed to load Kakao Maps SDK'));
    document.head.appendChild(script);
  });

  return kakaoScriptPromise;
}

/**
 * 카카오맵 SDK 기반 테크 기업 채용 지도 컴포넌트입니다.
 * 축소 시 지역별 클러스터 원으로 묶이고, 확대 시 회사별 핀(회사명·공고 수)으로 나뉩니다.
 * `KAKAO_MAP_APP_KEY`가 아직 설정되지 않은 환경에서는 지역별 분포 요약 카드로 안전하게 폴백합니다.
 */
export default function KakaoJobsMap({
  companies,
  selectedCompany,
  hoveredCompany = null,
  selectedRegions,
  onSelectCompany,
  onToggleRegion,
}: KakaoJobsMapProps) {
  const { kakaoMapAppKey } = usePublicConfig();
  const containerRef = useRef<HTMLDivElement | null>(null);
  const mapRef = useRef<KakaoMapInstance | null>(null);
  const clustererRef = useRef<KakaoClustererInstance | null>(null);
  const overlaysRef = useRef<KakaoCustomOverlayInstance[]>([]);
  const overlayEntriesRef = useRef<
    Map<
      string,
      { overlay: KakaoCustomOverlayInstance; badge: HTMLButtonElement; isActive: boolean }
    >
  >(new Map());
  const [sdkStatus, setSdkStatus] = useState<'idle' | 'ready' | 'error'>(
    kakaoMapAppKey ? 'idle' : 'error'
  );

  const regionGroups = useMemo(() => {
    const grouped = new Map<string, { count: number; companies: JobCompanySummary[] }>();
    for (const company of companies) {
      const entry = grouped.get(company.officeRegion) ?? { count: 0, companies: [] };
      entry.count += company.openCount;
      entry.companies.push(company);
      grouped.set(company.officeRegion, entry);
    }
    return Array.from(grouped.entries()).sort((a, b) => b[1].count - a[1].count);
  }, [companies]);

  useEffect(() => {
    if (!kakaoMapAppKey || !containerRef.current) return;

    let cancelled = false;
    loadKakaoMapsScript(kakaoMapAppKey)
      .then(() => {
        if (cancelled || !containerRef.current || !window.kakao?.maps) return;
        const maps = window.kakao.maps;
        if (!mapRef.current) {
          const map = new maps.Map(containerRef.current, {
            center: new maps.LatLng(37.511, 127.048),
            level: 7,
          });
          mapRef.current = map;
          clustererRef.current = new maps.MarkerClusterer({
            map,
            averageCenter: true,
            minLevel: 7,
            styles: [
              {
                width: '42px',
                height: '42px',
                background: 'rgba(79, 70, 229, 0.9)',
                borderRadius: '9999px',
                color: '#ffffff',
                textAlign: 'center',
                fontWeight: '700',
                fontSize: '12px',
                lineHeight: '42px',
                boxShadow: '0 4px 12px rgba(79, 70, 229, 0.35)',
              },
            ],
          });
        }
        setSdkStatus('ready');
      })
      .catch(() => {
        if (!cancelled) setSdkStatus('error');
      });

    return () => {
      cancelled = true;
    };
  }, [kakaoMapAppKey]);

  useEffect(() => {
    if (sdkStatus !== 'ready' || !mapRef.current || !clustererRef.current || !window.kakao?.maps) {
      return;
    }

    const maps = window.kakao.maps;
    const map = mapRef.current;
    const clusterer = clustererRef.current;

    clusterer.clear();
    for (const overlay of overlaysRef.current) {
      overlay.setMap(null);
    }
    overlaysRef.current = [];
    overlayEntriesRef.current.clear();

    const visibleCompanies =
      selectedRegions.length > 0
        ? companies.filter((c) => selectedRegions.includes(c.officeRegion))
        : companies;

    const markers: KakaoMarkerInstance[] = [];
    for (const company of visibleCompanies) {
      const pos = new maps.LatLng(company.latitude, company.longitude);
      const marker = new maps.Marker({ position: pos, title: company.nameKo });
      maps.event.addListener(marker, 'click', () => {
        onSelectCompany(selectedCompany === company.slug ? null : company.slug);
      });
      markers.push(marker);

      const isActive = selectedCompany === company.slug;
      const badge = document.createElement('button');
      badge.type = 'button';
      badge.textContent = `${company.nameKo} ${company.openCount}`;
      badge.className = isActive ? ACTIVE_BADGE_CLASS : DEFAULT_BADGE_CLASS;
      badge.onclick = () => {
        onSelectCompany(isActive ? null : company.slug);
      };

      const overlay = new maps.CustomOverlay({
        position: pos,
        content: badge,
        yAnchor: 2.1,
        zIndex: isActive ? 5 : 2,
      });
      overlay.setMap(map);
      overlaysRef.current.push(overlay);
      overlayEntriesRef.current.set(company.slug, { overlay, badge, isActive });
    }

    clusterer.addMarkers(markers);

    const focused = selectedCompany
      ? visibleCompanies.find((c) => c.slug === selectedCompany)
      : visibleCompanies.length === 1
        ? visibleCompanies[0]
        : null;
    if (focused) {
      map.panTo(new maps.LatLng(focused.latitude, focused.longitude));
    }
  }, [companies, onSelectCompany, sdkStatus, selectedCompany, selectedRegions]);

  // 1단계 목록 호버 시 지도 카메라는 고정한 채 해당 마커 배지만 부드럽게 강조합니다.
  useEffect(() => {
    for (const [slug, entry] of overlayEntriesRef.current.entries()) {
      const isHovered = hoveredCompany === slug;
      if (isHovered) {
        entry.badge.className = HOVERED_BADGE_CLASS;
        entry.overlay.setZIndex?.(10);
      } else if (entry.isActive) {
        entry.badge.className = ACTIVE_BADGE_CLASS;
        entry.overlay.setZIndex?.(5);
      } else {
        entry.badge.className = DEFAULT_BADGE_CLASS;
        entry.overlay.setZIndex?.(2);
      }
    }
  }, [hoveredCompany]);

  if (!kakaoMapAppKey || sdkStatus === 'error') {
    return (
      <div className="rounded-2xl border border-gray-200/80 bg-white p-5 shadow-sm">
        <div className="flex items-center gap-2 text-sm font-bold text-gray-900">
          <MapPin className="h-4 w-4 text-indigo-600" />
          <span>지역별 오피스 분포</span>
        </div>
        <p className="mt-1 break-keep text-xs leading-relaxed text-gray-500">
          지역을 클릭하면 해당 권역에 오피스가 있는 테크 기업 공고만 모아볼 수 있습니다.
        </p>

        <div className="mt-4 space-y-2">
          {regionGroups.map(([region, info]) => {
            const isSelected = selectedRegions.includes(region);
            return (
              <button
                key={region}
                type="button"
                onClick={() => onToggleRegion(region)}
                className={`flex w-full items-center justify-between rounded-xl border px-3.5 py-2.5 text-left transition-colors ${
                  isSelected
                    ? 'border-indigo-500 bg-indigo-50/70'
                    : 'border-gray-200/80 bg-gray-50/50 hover:border-indigo-200 hover:bg-indigo-50/20'
                }`}
              >
                <div className="min-w-0">
                  <p className="text-xs font-bold text-gray-900">{region}</p>
                  <p className="mt-0.5 truncate text-[11px] text-gray-500">
                    {info.companies.map((c) => c.nameKo).join(' · ')}
                  </p>
                </div>
                <span className="shadow-xs ml-3 shrink-0 rounded-full bg-white px-2.5 py-0.5 text-xs font-bold tabular-nums text-indigo-600">
                  {info.count}건
                </span>
              </button>
            );
          })}
        </div>

        <div className="mt-4 rounded-xl border border-dashed border-gray-200 bg-gray-50/70 p-3 text-[11px] leading-relaxed text-gray-500">
          <div className="flex items-center gap-1.5 font-semibold text-gray-700">
            <Building2 className="h-3.5 w-3.5 text-gray-400" />
            <span>카카오맵 인터랙티브 지도 연동 안내</span>
          </div>
          <p className="mt-1 break-keep">
            운영 환경에 <code className="rounded bg-white px-1 py-0.5">KAKAO_MAP_APP_KEY</code>를
            설정하면 이 영역에 확대·축소 및 클러스터링을 지원하는 카카오맵이 표시됩니다.
          </p>
        </div>
      </div>
    );
  }

  return (
    <div className="overflow-hidden rounded-2xl border border-gray-200/80 bg-white shadow-sm">
      <div className="flex items-center justify-between border-b border-gray-100 px-4 py-2.5">
        <div className="flex items-center gap-1.5 text-xs font-bold text-gray-900">
          <MapPin className="h-3.5 w-3.5 text-indigo-600" />
          <span>오피스 위치 지도</span>
        </div>
        {selectedCompany && (
          <button
            type="button"
            onClick={() => onSelectCompany(null)}
            className="text-[11px] font-semibold text-indigo-600 hover:text-indigo-700"
          >
            선택 해제
          </button>
        )}
      </div>
      <div ref={containerRef} className="h-[420px] w-full lg:h-[640px]" />
    </div>
  );
}
