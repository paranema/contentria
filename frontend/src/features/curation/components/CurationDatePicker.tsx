'use client';

import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { Calendar, ChevronDown, ChevronLeft, ChevronRight } from 'lucide-react';

interface CurationDatePickerProps {
  basePath: string;
  availableDates: string[];
  selectedDate: string | null;
  extraParams?: Record<string, string | null | undefined>;
}

function buildDateHref(
  basePath: string,
  date: string,
  extraParams?: Record<string, string | null | undefined>
): string {
  const qs = new URLSearchParams();
  qs.set('date', date);
  if (extraParams) {
    for (const [key, value] of Object.entries(extraParams)) {
      if (value) qs.set(key, value);
    }
  }
  return `${basePath}?${qs.toString()}`;
}

/**
 * 큐레이션 페이지 공통 날짜 선택기입니다.
 * 최대 30일치 스냅샷이 쌓여도 항상 한 줄로 유지되도록 이전/다음 버튼과 드롭다운으로 구성합니다.
 */
export default function CurationDatePicker({
  basePath,
  availableDates,
  selectedDate,
  extraParams,
}: CurationDatePickerProps) {
  const router = useRouter();

  if (availableDates.length === 0) {
    return null;
  }

  const currentDate =
    selectedDate && availableDates.includes(selectedDate) ? selectedDate : availableDates[0];
  const currentIndex = availableDates.indexOf(currentDate);
  // availableDates는 최신순(내림차순) 정렬이므로 +1이 이전 날짜, -1이 다음 날짜입니다.
  const prevDate =
    currentIndex < availableDates.length - 1 ? availableDates[currentIndex + 1] : null;
  const nextDate = currentIndex > 0 ? availableDates[currentIndex - 1] : null;

  return (
    <div
      className="shadow-xs inline-flex shrink-0 items-center rounded-xl border border-gray-200 bg-white p-1"
      aria-label="수집 날짜 선택"
    >
      {prevDate ? (
        <Link
          href={buildDateHref(basePath, prevDate, extraParams)}
          aria-label={`이전 날짜 (${prevDate})`}
          title={`이전 날짜 (${prevDate})`}
          className="inline-flex h-7 w-7 items-center justify-center rounded-lg text-gray-500 transition-colors hover:bg-gray-100 hover:text-gray-900"
        >
          <ChevronLeft className="h-4 w-4" />
        </Link>
      ) : (
        <span
          aria-disabled="true"
          className="inline-flex h-7 w-7 cursor-not-allowed items-center justify-center rounded-lg text-gray-300"
        >
          <ChevronLeft className="h-4 w-4" />
        </span>
      )}

      <div className="relative flex items-center">
        <Calendar className="pointer-events-none absolute left-2.5 h-3.5 w-3.5 text-indigo-500" />
        <select
          aria-label="날짜 선택"
          value={currentDate}
          onChange={(e) => {
            router.push(buildDateHref(basePath, e.target.value, extraParams));
          }}
          className="h-7 cursor-pointer appearance-none rounded-lg bg-transparent pl-7 pr-7 text-xs font-semibold tabular-nums text-gray-800 transition-colors hover:bg-gray-50 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
        >
          {availableDates.map((d) => (
            <option key={d} value={d}>
              {d}
            </option>
          ))}
        </select>
        <ChevronDown className="pointer-events-none absolute right-2 h-3.5 w-3.5 text-gray-400" />
      </div>

      {nextDate ? (
        <Link
          href={buildDateHref(basePath, nextDate, extraParams)}
          aria-label={`다음 날짜 (${nextDate})`}
          title={`다음 날짜 (${nextDate})`}
          className="inline-flex h-7 w-7 items-center justify-center rounded-lg text-gray-500 transition-colors hover:bg-gray-100 hover:text-gray-900"
        >
          <ChevronRight className="h-4 w-4" />
        </Link>
      ) : (
        <span
          aria-disabled="true"
          className="inline-flex h-7 w-7 cursor-not-allowed items-center justify-center rounded-lg text-gray-300"
        >
          <ChevronRight className="h-4 w-4" />
        </span>
      )}
    </div>
  );
}
