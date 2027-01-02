'use client';

import { useEffect, useRef, useState } from 'react';
import { ExternalLink, MapPin } from 'lucide-react';
import { usePublicConfig } from '@/shared/providers/PublicConfigProvider';
import type { JobCompanySummary } from '../types';
import { loadKakaoMapsScript } from './KakaoJobsMap';

interface KakaoCompanyMiniMapProps {
  company: JobCompanySummary;
}

/**
 * 2단계 공고 상세 패널 하단에 표시하는 단일 기업 전용 미니 오피스 위치 지도입니다.
 * 클러스터 없이 해당 기업의 핀만 주변 지하철역이 보이는 수준(level 4)으로 확대해 보여줍니다.
 */
export default function KakaoCompanyMiniMap({ company }: KakaoCompanyMiniMapProps) {
  const { kakaoMapAppKey } = usePublicConfig();
  const containerRef = useRef<HTMLDivElement | null>(null);
  const [sdkStatus, setSdkStatus] = useState<'idle' | 'ready' | 'error'>(
    kakaoMapAppKey ? 'idle' : 'error'
  );

  const directionsUrl = `https://map.kakao.com/link/to/${encodeURIComponent(company.nameKo)},${company.latitude},${company.longitude}`;

  useEffect(() => {
    if (!kakaoMapAppKey || !containerRef.current) return;

    let cancelled = false;
    loadKakaoMapsScript(kakaoMapAppKey)
      .then(() => {
        if (cancelled || !containerRef.current || !window.kakao?.maps) return;
        const maps = window.kakao.maps;
        containerRef.current.innerHTML = '';

        const pos = new maps.LatLng(company.latitude, company.longitude);
        const map = new maps.Map(containerRef.current, {
          center: pos,
          level: 4,
        });

        const marker = new maps.Marker({ position: pos, title: company.nameKo });
        marker.setMap(map);

        const badge = document.createElement('div');
        badge.textContent = company.nameKo;
        badge.className =
          'rounded-full bg-indigo-600 px-2.5 py-1 text-[11px] font-bold text-white shadow-md ring-2 ring-white';

        const overlay = new maps.CustomOverlay({
          position: pos,
          content: badge,
          yAnchor: 2.1,
          zIndex: 5,
        });
        overlay.setMap(map);

        setSdkStatus('ready');
      })
      .catch(() => {
        if (!cancelled) setSdkStatus('error');
      });

    return () => {
      cancelled = true;
    };
  }, [company.latitude, company.longitude, company.nameKo, kakaoMapAppKey]);

  return (
    <div className="overflow-hidden rounded-2xl border border-gray-200/80 bg-white shadow-sm">
      <div className="flex flex-wrap items-center justify-between gap-2 border-b border-gray-100 px-4 py-3 sm:px-5">
        <div className="min-w-0">
          <div className="flex items-center gap-1.5 text-xs font-bold text-gray-900">
            <MapPin className="h-3.5 w-3.5 text-indigo-600" />
            <span>{company.nameKo} 오피스 위치</span>
          </div>
          <p className="mt-0.5 truncate text-xs text-gray-500">{company.officeAddress}</p>
        </div>

        <a
          href={directionsUrl}
          target="_blank"
          rel="noopener noreferrer"
          className="inline-flex shrink-0 items-center gap-1 rounded-lg border border-gray-200 bg-white px-2.5 py-1.5 text-xs font-semibold text-gray-700 transition-colors hover:border-indigo-200 hover:text-indigo-600"
        >
          <span>카카오맵 길찾기</span>
          <ExternalLink className="h-3 w-3" />
        </a>
      </div>

      {kakaoMapAppKey && sdkStatus !== 'error' ? (
        <div ref={containerRef} className="h-[220px] w-full bg-gray-50" />
      ) : (
        <div className="px-5 py-4 text-xs text-gray-500">
          위 버튼에서 카카오맵으로 정확한 오피스 위치와 출퇴근 경로를 확인할 수 있습니다.
        </div>
      )}
    </div>
  );
}
