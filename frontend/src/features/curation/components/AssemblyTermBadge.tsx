'use client';

import { useState } from 'react';
import { HelpCircle } from 'lucide-react';

interface AssemblyTermBadgeProps {
  label: string;
  description: string;
  variant: 'status' | 'committee';
}

/**
 * 국회 법안의 처리 상태·소관위원회 용어를 쉬운 표현으로 보여주고,
 * 마우스 호버나 클릭(모바일 탭) 시 한 줄 설명 툴팁을 띄워주는 컴포넌트입니다.
 */
export default function AssemblyTermBadge({ label, description, variant }: AssemblyTermBadgeProps) {
  const [open, setOpen] = useState(false);

  const buttonClass =
    variant === 'status'
      ? 'inline-flex items-center gap-1 rounded-full bg-amber-50 px-2 py-0.5 text-[11px] font-semibold text-amber-800 transition-colors hover:bg-amber-100'
      : 'inline-flex items-center gap-1 text-xs font-medium text-gray-500 transition-colors hover:text-gray-800';

  return (
    <span className="group relative inline-flex items-center" onMouseLeave={() => setOpen(false)}>
      <button
        type="button"
        onClick={() => setOpen((prev) => !prev)}
        onBlur={() => setOpen(false)}
        aria-expanded={open}
        aria-label={`${label} 설명 보기`}
        className={buttonClass}
      >
        <span>{label}</span>
        <HelpCircle className="h-3 w-3 shrink-0 opacity-60" />
      </button>

      <span
        role="tooltip"
        className={`pointer-events-none absolute left-0 top-full z-20 mt-1.5 w-64 rounded-xl border border-gray-200 bg-gray-900 px-3 py-2 text-[11px] font-normal leading-relaxed text-gray-100 shadow-lg transition-opacity ${
          open
            ? 'visible opacity-100'
            : 'invisible opacity-0 group-hover:visible group-hover:opacity-100'
        }`}
      >
        {description}
      </span>
    </span>
  );
}
