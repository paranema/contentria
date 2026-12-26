interface LanguageBadgeProps {
  language: string;
  size?: 'xs' | 'sm';
}

const LANGUAGE_COLORS: Record<string, string> = {
  python: '#3572A5',
  typescript: '#3178C6',
  javascript: '#F1E05A',
  'c++': '#F34B7D',
  c: '#555555',
  go: '#00ADD8',
  rust: '#DEA584',
  java: '#B07219',
  kotlin: '#A97BFF',
  swift: '#F05138',
  dart: '#00B4AB',
  'c#': '#178600',
  ruby: '#701516',
  php: '#4F5D95',
  shell: '#89E051',
  html: '#E34C26',
  css: '#663399',
  vue: '#41B883',
  svelte: '#FF3E00',
  'jupyter notebook': '#DA5B0B',
  zig: '#EC915C',
  lua: '#000080',
  elixir: '#6E4A7E',
  scala: '#C22D40',
  dockerfile: '#384D54',
};

function getLanguageColor(language: string): string {
  return LANGUAGE_COLORS[language.trim().toLowerCase()] ?? '#94A3B8';
}

/**
 * GitHub 공식 언어 색상의 컬러 도트와 연한 회색 배지로 프로그래밍 언어를 표시합니다.
 */
export default function LanguageBadge({ language, size = 'sm' }: LanguageBadgeProps) {
  const color = getLanguageColor(language);
  const textClass =
    size === 'xs' ? 'px-2 py-0.5 text-[10px] font-medium' : 'px-2 py-0.5 text-[11px] font-medium';

  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-full bg-slate-100 text-slate-700 ${textClass}`}
    >
      <span
        aria-hidden="true"
        className="h-1.5 w-1.5 shrink-0 rounded-full"
        style={{ backgroundColor: color }}
      />
      <span>{language}</span>
    </span>
  );
}
