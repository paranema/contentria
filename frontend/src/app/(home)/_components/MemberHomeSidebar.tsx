import UserAvatar from '@/app/_components/UserAvatar';
import { SubscribedBlog } from '@/features/interaction/types';
import { MyProfile } from '@/features/member/types';
import { BlogView, MAX_BLOGS_PER_MEMBER } from '@/features/publishing/types';
import { PATHS } from '@/shared/constants/paths';
import { ArrowUpRight, Bookmark, LayoutDashboard, Plus, SquarePen } from 'lucide-react';
import Link from 'next/link';

interface MemberHomeSidebarProps {
  user: MyProfile;
  blogs: BlogView[];
  subscriptions: SubscribedBlog[];
  subscriberCounts: Record<string, number>;
}

/**
 * 로그인한 회원이 홈 화면 우측에서 내 블로그 이동·새 글 작성·구독 블로그 탐색을 바로 수행할 수 있는 사이드바입니다.
 */
export default function MemberHomeSidebar({
  user,
  blogs,
  subscriptions,
  subscriberCounts,
}: MemberHomeSidebarProps) {
  return (
    <aside className="space-y-5 lg:sticky lg:top-24 lg:self-start">
      {/* 내 공간 카드 */}
      <div className="rounded-2xl border border-gray-200/80 bg-white p-5 shadow-sm">
        <div className="flex items-center gap-3">
          <div className="relative h-11 w-11 shrink-0 overflow-hidden rounded-full border border-gray-200">
            <UserAvatar user={user} size={44} />
          </div>
          <div className="min-w-0">
            <p className="truncate text-sm font-bold text-gray-900">{user.displayName}</p>
            <p className="truncate text-xs text-gray-500">{user.email}</p>
          </div>
        </div>

        {blogs.length > 0 ? (
          <>
            <div className="mt-4 space-y-1.5 border-t border-gray-100 pt-3.5">
              <div className="flex items-center justify-between">
                <p className="text-xs font-medium text-gray-400">
                  내 블로그 ({blogs.length}/{MAX_BLOGS_PER_MEMBER})
                </p>
                {blogs.length < MAX_BLOGS_PER_MEMBER && (
                  <Link
                    href="/dashboard/welcome"
                    className="inline-flex items-center gap-0.5 text-xs font-semibold text-indigo-600 hover:text-indigo-700"
                  >
                    <Plus className="h-3 w-3" />
                    <span>추가 개설</span>
                  </Link>
                )}
              </div>
              {blogs.map((blog) => (
                <Link
                  key={blog.blogId}
                  href={`/@${blog.slug}`}
                  className="group flex items-center justify-between rounded-lg px-2.5 py-2 transition-colors hover:bg-gray-50"
                >
                  <div className="min-w-0">
                    <p className="truncate text-sm font-medium text-gray-800 group-hover:text-indigo-600">
                      {blog.title}
                    </p>
                    <p className="truncate text-xs text-gray-400">@{blog.slug}</p>
                  </div>
                  <ArrowUpRight className="h-4 w-4 shrink-0 text-gray-400 group-hover:text-indigo-600" />
                </Link>
              ))}
            </div>

            <div className="mt-4 grid grid-cols-2 gap-2">
              <Link
                href="/dashboard/posts/new"
                className="inline-flex items-center justify-center gap-1.5 rounded-xl bg-indigo-600 px-3 py-2 text-xs font-semibold text-white transition hover:bg-indigo-700"
              >
                <SquarePen className="h-3.5 w-3.5" />새 글 쓰기
              </Link>
              <Link
                href={PATHS.DASHBOARD}
                className="inline-flex items-center justify-center gap-1.5 rounded-xl border border-gray-200 bg-white px-3 py-2 text-xs font-medium text-gray-700 transition hover:bg-gray-50"
              >
                <LayoutDashboard className="h-3.5 w-3.5" />내 공간
              </Link>
            </div>
          </>
        ) : (
          <div className="mt-4 space-y-2 rounded-xl bg-indigo-50/70 p-3.5">
            <p className="break-keep text-xs leading-relaxed text-indigo-950">
              아직 개설한 블로그가 없습니다. 나만의 주소로 첫 블로그를 만들어 보세요.
            </p>
            <Link
              href="/dashboard/welcome"
              className="inline-flex w-full items-center justify-center gap-1 rounded-lg bg-indigo-600 px-3 py-2 text-xs font-semibold text-white transition hover:bg-indigo-700"
            >
              <Plus className="h-3.5 w-3.5" />첫 블로그 개설하기
            </Link>
            <Link
              href={PATHS.COFFEE_CHATS}
              className="inline-flex w-full items-center justify-center gap-1 rounded-lg border border-indigo-200/80 bg-white px-3 py-1.5 text-xs font-medium text-gray-700 transition hover:bg-gray-50"
            >
              <LayoutDashboard className="h-3.5 w-3.5 text-gray-500" />내 공간 열기
            </Link>
          </div>
        )}
      </div>

      {/* 구독 중인 블로그 카드 */}
      <div className="rounded-2xl border border-gray-200/80 bg-white p-5 shadow-sm">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-1.5">
            <Bookmark className="h-4 w-4 text-indigo-600" />
            <h3 className="text-sm font-bold text-gray-900">구독 중인 블로그</h3>
          </div>
          <Link
            href="/dashboard/subscriptions"
            className="text-xs font-medium text-gray-500 hover:text-indigo-600"
          >
            전체 관리
          </Link>
        </div>

        {subscriptions.length === 0 ? (
          <p className="mt-3 break-keep text-xs leading-relaxed text-gray-500">
            구독 중인 블로그가 없습니다. 관심 있는 글의 블로그에서 구독 버튼을 눌러 모아보세요.
          </p>
        ) : (
          <ul className="mt-3 space-y-1">
            {subscriptions.slice(0, 5).map((sub) => (
              <li key={sub.blogId}>
                <Link
                  href={`/@${sub.slug}`}
                  className="group flex items-center justify-between rounded-lg px-2.5 py-2 transition-colors hover:bg-gray-50"
                >
                  <span className="truncate text-sm font-medium text-gray-800 group-hover:text-indigo-600">
                    @{sub.slug}
                  </span>
                  <span className="shrink-0 text-xs text-gray-400">
                    구독자 {subscriberCounts[sub.blogId] ?? 0}명
                  </span>
                </Link>
              </li>
            ))}
          </ul>
        )}
      </div>
    </aside>
  );
}
