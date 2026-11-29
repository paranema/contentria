import { MyProfile } from '@/features/member/types';
import UserAvatar from './UserAvatar';
import { Home, LayoutDashboard, LogOut, Settings } from 'lucide-react';
import Link from 'next/link';

interface ProfileDropdownProps {
  user: MyProfile | null | undefined;
  onClose: () => void;
  onLogout: () => void;
}

const ProfileDropdown = ({ user, onClose, onLogout }: ProfileDropdownProps) => {
  return (
    <div className="absolute right-0 z-30 mt-2 w-64 rounded-xl border border-gray-200 bg-white shadow-lg focus:outline-none">
      <div className="border-b border-gray-100 px-4 py-3.5">
        <div className="flex items-center">
          <div className="relative h-10 w-10 flex-shrink-0 overflow-hidden rounded-full border border-gray-200">
            <UserAvatar user={user} size={40} />
          </div>
          <div className="ml-3 min-w-0 text-left">
            <p className="truncate text-sm font-semibold text-gray-900">
              {user?.displayName || '사용자'}
            </p>
            <p className="truncate text-xs text-gray-500">{user?.email || ''}</p>
          </div>
        </div>
      </div>

      <div className="py-1.5">
        <Link
          href="/dashboard"
          className="flex items-center px-4 py-2 text-sm text-gray-700 transition-colors hover:bg-gray-50"
          onClick={onClose}
        >
          <LayoutDashboard size={16} className="mr-3 text-gray-400" />
          <span>대시보드</span>
        </Link>
        <Link
          href="/dashboard/settings"
          className="flex items-center px-4 py-2 text-sm text-gray-700 transition-colors hover:bg-gray-50"
          onClick={onClose}
        >
          <Settings size={16} className="mr-3 text-gray-400" />
          <span>설정</span>
        </Link>
        <Link
          href="/"
          className="flex items-center px-4 py-2 text-sm text-gray-700 transition-colors hover:bg-gray-50"
          onClick={onClose}
        >
          <Home size={16} className="mr-3 text-gray-400" />
          <span>홈</span>
        </Link>
      </div>

      <div className="border-t border-gray-100 py-1.5">
        <button
          type="button"
          onClick={() => {
            onLogout();
            onClose();
          }}
          className="flex w-full items-center px-4 py-2 text-left text-sm text-gray-600 transition-colors hover:bg-gray-50"
        >
          <LogOut size={16} className="mr-3 text-gray-400" />
          <span>로그아웃</span>
        </button>
      </div>
    </div>
  );
};

export default ProfileDropdown;
