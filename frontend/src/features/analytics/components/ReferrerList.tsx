'use client';

import { Compass } from 'lucide-react';
import { ReferrerTraffic } from '../types';

interface ReferrerListProps {
  referrers: ReferrerTraffic[];
  emptyMessage?: string;
}

const CATEGORY_META: Record<string, { label: string; badgeClass: string; barClass: string }> = {
  search: {
    label: '검색',
    badgeClass: 'bg-emerald-50 text-emerald-700',
    barClass: 'bg-emerald-500/85',
  },
  direct: {
    label: '직접',
    badgeClass: 'bg-slate-100 text-slate-700',
    barClass: 'bg-slate-500/80',
  },
  internal: {
    label: '내부',
    badgeClass: 'bg-indigo-50 text-indigo-700',
    barClass: 'bg-indigo-500/85',
  },
  community: {
    label: '커뮤니티',
    badgeClass: 'bg-amber-50 text-amber-700',
    barClass: 'bg-amber-500/85',
  },
  social: {
    label: 'SNS',
    badgeClass: 'bg-sky-50 text-sky-700',
    barClass: 'bg-sky-500/85',
  },
  external: {
    label: '외부',
    badgeClass: 'bg-violet-50 text-violet-700',
    barClass: 'bg-violet-500/85',
  },
};

export default function ReferrerList({
  referrers,
  emptyMessage = '선택한 기간에 집계된 유입 경로가 아직 없습니다.',
}: ReferrerListProps) {
  if (referrers.length === 0) {
    return (
      <div className="flex flex-col items-center justify-center rounded-xl border border-dashed border-gray-200 py-10 text-center">
        <Compass className="mb-2 h-6 w-6 text-gray-300" aria-hidden="true" />
        <p className="text-xs text-gray-500">{emptyMessage}</p>
      </div>
    );
  }

  const totalViews = referrers.reduce((sum, item) => sum + item.views, 0);
  const maxViews = Math.max(1, ...referrers.map((item) => item.views));

  return (
    <div className="space-y-3">
      {referrers.map((item) => {
        const meta = CATEGORY_META[item.category] ?? CATEGORY_META.external;
        const barPct = Math.round((item.views / maxViews) * 100);
        const sharePct = totalViews > 0 ? Math.round((item.views / totalViews) * 100) : 0;

        return (
          <div key={item.sourceKey} className="space-y-1">
            <div className="flex items-center justify-between gap-2 text-xs">
              <div className="flex min-w-0 items-center gap-2">
                <span
                  className={`shrink-0 rounded-md px-1.5 py-0.5 text-[10px] font-semibold ${meta.badgeClass}`}
                >
                  {meta.label}
                </span>
                <span className="truncate font-semibold text-gray-800" title={item.label}>
                  {item.label}
                </span>
              </div>
              <div className="flex shrink-0 items-center gap-2.5 tabular-nums text-gray-500">
                <span className="text-[11px] text-gray-400">{sharePct}%</span>
                <span>
                  방문자{' '}
                  <strong className="font-semibold text-gray-800">
                    {item.visitors.toLocaleString()}
                  </strong>
                  명
                </span>
                <span>
                  조회{' '}
                  <strong className="font-bold text-gray-900">{item.views.toLocaleString()}</strong>
                  회
                </span>
              </div>
            </div>
            <div className="h-2 w-full overflow-hidden rounded-full bg-gray-100">
              <div
                style={{ width: `${item.views > 0 ? Math.max(barPct, 2) : 0}%` }}
                className={`h-full rounded-full transition-all duration-300 ${meta.barClass}`}
              />
            </div>
          </div>
        );
      })}
    </div>
  );
}
