import { Metadata } from 'next';
import { notFound } from 'next/navigation';
import { getMyProfile } from '@/features/member/api/profile';
import { getAdminMembers } from '../_api/admin';
import AdminMembersClient from './_components/AdminMembersClient';

export const metadata: Metadata = {
  title: '회원 관리',
};

interface AdminMembersPageProps {
  searchParams: Promise<{
    q?: string;
    status?: string;
    adminOnly?: string;
    page?: string;
  }>;
}

const ALLOWED_STATUSES = new Set(['ACTIVE', 'SUSPENDED', 'DELETED']);

export default async function AdminMembersPage({ searchParams }: AdminMembersPageProps) {
  const params = await searchParams;
  const q = params.q?.trim() ?? '';
  const normalizedStatus = params.status?.trim().toUpperCase() ?? '';
  const status = ALLOWED_STATUSES.has(normalizedStatus) ? normalizedStatus : '';
  const adminOnly = params.adminOnly === 'true';

  const currentPage = params.page ? Math.max(0, parseInt(params.page, 10) - 1) : 0;
  if (params.page && (Number.isNaN(currentPage) || parseInt(params.page, 10) < 1)) {
    notFound();
  }

  const [profile, memberPage] = await Promise.all([
    getMyProfile(),
    getAdminMembers({
      q: q || undefined,
      status: status || undefined,
      adminOnly,
      page: currentPage,
      size: 20,
    }),
  ]);

  if (currentPage >= memberPage.totalPages && memberPage.totalPages > 0) {
    notFound();
  }

  return (
    <AdminMembersClient
      memberPage={memberPage}
      currentAdminId={profile.accountId}
      filters={{ q, status, adminOnly }}
    />
  );
}
