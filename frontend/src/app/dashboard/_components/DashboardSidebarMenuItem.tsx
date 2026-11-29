import Link from 'next/link';

const SidebarMenuItem = ({
  path,
  label,
  icon,
  isActive,
  disabled,
  onClick,
}: {
  path: string;
  label: string;
  icon: React.ReactNode;
  isActive: boolean;
  disabled: boolean;
  onClick?: () => void;
}) => {
  const commonClasses = 'flex items-center gap-2.5 rounded-xl px-3 py-2 text-sm transition-colors';

  if (disabled) {
    return (
      <span className={`${commonClasses} cursor-not-allowed text-gray-300`}>
        <span className="shrink-0">{icon}</span>
        <span className="truncate">{label}</span>
      </span>
    );
  }

  const activeClasses = isActive
    ? 'bg-indigo-50 font-semibold text-indigo-600'
    : 'font-medium text-gray-600 hover:bg-gray-50 hover:text-gray-900';

  return (
    <Link href={path} onClick={onClick} className={`${commonClasses} ${activeClasses}`}>
      <span className={`shrink-0 ${isActive ? 'text-indigo-600' : 'text-gray-400'}`}>{icon}</span>
      <span className="truncate">{label}</span>
    </Link>
  );
};

export default SidebarMenuItem;
