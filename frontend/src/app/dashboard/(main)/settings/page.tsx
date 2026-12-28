import { getBlogCoffeeChatSetting } from '@/features/coffeechat/api/coffeeChat';
import CoffeeChatSettingsCard from '@/features/coffeechat/components/CoffeeChatSettingsCard';
import { getActiveBlog } from '@/features/publishing/api/blogs';
import { getMyCredentials } from '@/features/member/api/account';
import { getMyProfile } from '@/features/member/api/profile';
import BlogDeleteCard from '@/features/publishing/components/dashboard/BlogDeleteCard';
import BlogSettingsForm from '@/features/publishing/components/dashboard/BlogSettingsForm';
import EmailChangeCard from '@/features/member/components/account/EmailChangeCard';
import LoginMethodsCard from '@/features/member/components/account/LoginMethodsCard';
import PasswordCard from '@/features/member/components/account/PasswordCard';
import WithdrawalCard from '@/features/member/components/account/WithdrawalCard';
import ProfileSettingsCard from './_components/ProfileSettingsCard';
import { accountErrorMessage } from '@/features/member/errors';
import { Alert, AlertDescription } from '@/shared/ui/alert';
import { Metadata } from 'next';

export const metadata: Metadata = {
  title: '설정 | 대시보드',
};

/**
 * Google 계정 연동 후 API 서버가 리다이렉트(`?linked=true` 또는 `?error=<code>`, MEMBER_SOCIAL_LINK_RESULT_URL)하는 설정 페이지입니다.
 */
export default async function SettingsPage({
  searchParams,
}: {
  searchParams: Promise<{ linked?: string; error?: string }>;
}) {
  const { linked, error } = await searchParams;
  const [profile, providers, { blogs, activeBlog }] = await Promise.all([
    getMyProfile(),
    getMyCredentials(),
    getActiveBlog(),
  ]);
  const coffeeChatSetting = activeBlog ? await getBlogCoffeeChatSetting(activeBlog.slug) : null;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-gray-900">설정</h1>
        <p className="mt-1 text-sm text-gray-500">
          선택된 블로그 설정과 회원 계정 보안 설정을 관리합니다.
        </p>
      </div>

      {linked === 'true' && (
        <Alert className="max-w-2xl">
          <AlertDescription>Google 계정을 연동했습니다.</AlertDescription>
        </Alert>
      )}
      {error && (
        <Alert variant="destructive" className="max-w-2xl">
          <AlertDescription>{accountErrorMessage({ code: error })}</AlertDescription>
        </Alert>
      )}

      {activeBlog && (
        <section key={activeBlog.blogId} className="space-y-6">
          <div>
            <div className="flex items-center gap-2">
              <h2 className="text-lg font-bold tracking-tight text-gray-900">블로그 관리</h2>
              <span className="rounded-md bg-indigo-50 px-2 py-0.5 font-mono text-xs font-semibold text-indigo-700">
                @{activeBlog.slug}
              </span>
            </div>
            <p className="mt-0.5 text-xs text-gray-500">
              사이드바의 블로그 운영 메뉴에서 다른 블로그로 전환해 개별 설정할 수 있습니다.
            </p>
          </div>

          <BlogSettingsForm blog={activeBlog} />
          <CoffeeChatSettingsCard blogSlug={activeBlog.slug} initialSetting={coffeeChatSetting} />
          <BlogDeleteCard blog={activeBlog} totalBlogsCount={blogs.length} />
        </section>
      )}

      {activeBlog && <hr className="max-w-2xl border-gray-200" />}

      <section className="space-y-6">
        {activeBlog && (
          <div>
            <h2 className="text-lg font-bold tracking-tight text-gray-900">계정 및 보안</h2>
            <p className="mt-0.5 text-xs text-gray-500">
              블로그와 별개로 회원 프로필, 로그인 수단, 계정 탈퇴를 관리합니다.
            </p>
          </div>
        )}

        <ProfileSettingsCard initialProfile={profile} />

        <LoginMethodsCard providers={providers} />

        <PasswordCard hasPassword={providers.includes('EMAIL')} email={profile.email} />

        <EmailChangeCard email={profile.email} />

        <WithdrawalCard email={profile.email} />
      </section>
    </div>
  );
}
