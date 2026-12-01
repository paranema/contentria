import { Metadata } from 'next';
import { AdminRange, getAdminOverview } from './_api/admin';
import AdminOverviewClient from './_components/AdminOverviewClient';

export const metadata: Metadata = {
  title: '플랫폼 현황',
};

interface AdminOverviewPageProps {
  searchParams: Promise<{
    range?: string;
  }>;
}

function parseAdminRange(raw?: string): AdminRange {
  if (raw === '30days' || raw === '90days') return raw;
  return '2weeks';
}

export default async function AdminOverviewPage({ searchParams }: AdminOverviewPageProps) {
  const { range: rawRange } = await searchParams;
  const range = parseAdminRange(rawRange);
  const overview = await getAdminOverview(range);

  return <AdminOverviewClient overview={overview} range={range} />;
}
