import Link from 'next/link';

const SidebarMenuItem = ({
  path,
  label,
  icon,
  isActive,
  disabled,
  badgeCount = 0,
  onClick,
}: {
  path: string;
  label: string;
  icon: React.ReactNode;
  isActive: boolean;
  disabled: boolean;
  badgeCount?: number;
  onClick?: () => void;
}) => {
  const commonClasses =
    'flex items-center justify-between gap-2 rounded-xl px-3 py-2 text-sm transition-colors';

  if (disabled) {
    return (
      <span className={`${commonClasses} cursor-not-allowed text-gray-300`}>
        <span className="flex min-w-0 items-center gap-2.5">
          <span className="shrink-0">{icon}</span>
          <span className="truncate">{label}</span>
        </span>
      </span>
    );
  }

  const activeClasses = isActive
    ? 'bg-indigo-50 font-semibold text-indigo-600'
    : 'font-medium text-gray-600 hover:bg-gray-50 hover:text-gray-900';

  return (
    <Link href={path} onClick={onClick} className={`${commonClasses} ${activeClasses}`}>
      <span className="flex min-w-0 items-center gap-2.5">
        <span className={`shrink-0 ${isActive ? 'text-indigo-600' : 'text-gray-400'}`}>{icon}</span>
        <span className="truncate">{label}</span>
      </span>
      {badgeCount > 0 && (
        <span className="flex h-5 min-w-5 shrink-0 items-center justify-center rounded-full bg-indigo-600 px-1.5 text-[10px] font-bold leading-none text-white">
          {badgeCount > 99 ? '99+' : badgeCount}
        </span>
      )}
    </Link>
  );
};

export default SidebarMenuItem;
