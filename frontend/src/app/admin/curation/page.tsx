import { getAdminCurationStatuses } from '../_api/admin';
import AdminCurationClient from './_components/AdminCurationClient';

export default async function AdminCurationPage() {
  const initialJobs = await getAdminCurationStatuses();
  return <AdminCurationClient initialJobs={initialJobs} />;
}
