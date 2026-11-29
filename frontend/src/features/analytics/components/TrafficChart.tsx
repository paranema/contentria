import {
  CartesianGrid,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { DailyTraffic } from '../types';

/** 차트 선과 대시보드 카드 헤더의 범례가 동일한 색상을 공유하도록 시리즈 정의를 일원화합니다. */
export const TRAFFIC_SERIES = [
  { key: 'views', name: '조회수', color: '#0ea5e9' },
  { key: 'visitors', name: '방문자 수', color: '#4f46e5' },
] as const;

const formatShortDate = (iso: string) => {
  const [, month, day] = iso.split('-').map(Number);
  if (!month || !day) return iso;
  return `${month}/${day}`;
};

const formatKoreanDate = (iso: string) => {
  const [, month, day] = iso.split('-').map(Number);
  if (!month || !day) return iso;
  return `${month}월 ${day}일`;
};

interface CustomTooltipProps {
  active?: boolean;
  label?: string;
  payload?: { dataKey?: string; name?: string; value?: number; color?: string }[];
}

function CustomTooltip({ active, label, payload }: CustomTooltipProps) {
  if (!active || !payload?.length || !label) return null;

  return (
    <div className="rounded-xl border border-gray-200 bg-white px-3.5 py-2.5 shadow-md">
      <p className="mb-1.5 text-xs font-semibold text-gray-900">{formatKoreanDate(label)}</p>
      <div className="space-y-1">
        {payload.map((entry) => (
          <div key={entry.dataKey} className="flex items-center justify-between gap-4 text-xs">
            <span className="flex items-center gap-1.5 text-gray-600">
              <span className="h-2 w-2 rounded-full" style={{ backgroundColor: entry.color }} />
              {entry.name}
            </span>
            <span className="font-semibold tabular-nums text-gray-900">
              {(entry.value ?? 0).toLocaleString()}
            </span>
          </div>
        ))}
      </div>
    </div>
  );
}

const TrafficChart = ({ data }: { data: DailyTraffic[] }) => {
  return (
    <ResponsiveContainer width="100%" height={280}>
      <LineChart data={data} margin={{ top: 10, right: 12, left: 4, bottom: 8 }}>
        <CartesianGrid strokeDasharray="3 3" stroke="#f1f5f9" vertical={false} />
        <XAxis
          dataKey="date"
          minTickGap={24}
          tickFormatter={formatShortDate}
          tick={{ fontSize: 11, fill: '#6b7280' }}
          tickLine={false}
          axisLine={{ stroke: '#e5e7eb' }}
        />
        <YAxis hide allowDecimals={false} />
        <Tooltip content={<CustomTooltip />} cursor={{ stroke: '#e2e8f0', strokeWidth: 1 }} />
        {TRAFFIC_SERIES.map((series) => (
          <Line
            key={series.key}
            type="monotone"
            dataKey={series.key}
            name={series.name}
            stroke={series.color}
            strokeWidth={2.25}
            dot={false}
            activeDot={{ r: 4, strokeWidth: 0 }}
          />
        ))}
      </LineChart>
    </ResponsiveContainer>
  );
};

export default TrafficChart;
