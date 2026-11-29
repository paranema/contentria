import { ReactNode } from 'react';
import { AlertCircle, AlertOctagon, AlertTriangle, Info, Lightbulb } from 'lucide-react';

export type AdmonitionType = 'note' | 'tip' | 'info' | 'caution' | 'warning' | 'danger';

const CONFIG: Record<
  AdmonitionType,
  {
    label: string;
    container: string;
    accent: string;
    icon: ReactNode;
  }
> = {
  note: {
    label: '노트',
    container: 'border-blue-200/80 border-l-blue-500 bg-blue-50/60',
    accent: 'text-blue-700',
    icon: <Info className="h-4 w-4" aria-hidden />,
  },
  tip: {
    label: '팁',
    container: 'border-emerald-200/80 border-l-emerald-500 bg-emerald-50/60',
    accent: 'text-emerald-700',
    icon: <Lightbulb className="h-4 w-4" aria-hidden />,
  },
  info: {
    label: '정보',
    container: 'border-sky-200/80 border-l-sky-500 bg-sky-50/60',
    accent: 'text-sky-700',
    icon: <Info className="h-4 w-4" aria-hidden />,
  },
  caution: {
    label: '주의',
    container: 'border-amber-200/80 border-l-amber-500 bg-amber-50/60',
    accent: 'text-amber-700',
    icon: <AlertTriangle className="h-4 w-4" aria-hidden />,
  },
  warning: {
    label: '경고',
    container: 'border-orange-200/80 border-l-orange-500 bg-orange-50/60',
    accent: 'text-orange-700',
    icon: <AlertCircle className="h-4 w-4" aria-hidden />,
  },
  danger: {
    label: '위험',
    container: 'border-red-200/80 border-l-red-500 bg-red-50/60',
    accent: 'text-red-700',
    icon: <AlertOctagon className="h-4 w-4" aria-hidden />,
  },
};

export function isAdmonitionType(value: string): value is AdmonitionType {
  return value in CONFIG;
}

export default function Admonition({
  type,
  children,
}: {
  type: AdmonitionType;
  children: ReactNode;
}) {
  const config = CONFIG[type];
  return (
    <aside
      role="note"
      className={`my-6 rounded-xl border border-l-4 px-5 py-4 text-[0.95em] leading-relaxed [&>p:first-of-type]:mt-0 [&>p:last-of-type]:mb-0 ${config.container}`}
    >
      <div className={`mb-1.5 flex items-center gap-1.5 text-sm font-bold ${config.accent}`}>
        {config.icon}
        <span>{config.label}</span>
      </div>
      {children}
    </aside>
  );
}
