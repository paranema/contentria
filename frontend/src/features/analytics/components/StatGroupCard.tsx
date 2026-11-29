import { ReactNode } from 'react';

interface StatGroupCardProps {
  title: string;
  icon?: ReactNode;
  items: { label: string; value: number; highlight?: boolean }[];
}

/**
 * 하나의 지표(조회수·방문자 수)를 오늘·어제·누적 3열 카드로 묶어 표시합니다.
 */
export default function StatGroupCard({ title, icon, items }: StatGroupCardProps) {
  return (
    <div className="rounded-2xl border border-gray-200/80 bg-white p-6 shadow-sm">
      <div className="mb-4 flex items-center gap-2">
        {icon && (
          <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-indigo-50 text-indigo-600">
            {icon}
          </span>
        )}
        <h2 className="text-base font-bold text-gray-900">{title}</h2>
      </div>

      <div className="grid grid-cols-3 divide-x divide-gray-100">
        {items.map((item, idx) => (
          <div
            key={item.label}
            className={`${idx === 0 ? 'pr-3' : idx === 1 ? 'px-3' : 'pl-3'} min-w-0`}
          >
            <p className="text-xs font-medium text-gray-400">{item.label}</p>
            <p
              className={`mt-1.5 truncate text-2xl font-extrabold tabular-nums tracking-tight ${
                item.highlight ? 'text-indigo-600' : 'text-gray-900'
              }`}
            >
              {item.value.toLocaleString()}
            </p>
          </div>
        ))}
      </div>
    </div>
  );
}
