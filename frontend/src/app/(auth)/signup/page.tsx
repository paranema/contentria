import SignUpContainer from '@/features/member/components/signup/SignUpContainer';
import { sanitizeInternalRedirect } from '@/shared/lib/authRedirect';

export default async function SignUpPage({
  searchParams,
}: {
  searchParams: Promise<{ redirect?: string }>;
}) {
  const { redirect } = await searchParams;
  return <SignUpContainer redirectTo={sanitizeInternalRedirect(redirect)} />;
}
