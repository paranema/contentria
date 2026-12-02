import Link from 'next/link';
import { LayoutDashboard, SquarePen } from 'lucide-react';
import { getBlogCoffeeChatSetting } from '@/features/coffeechat/api/coffeeChat';
import BlogCoffeeChatSidebarCard from '@/features/coffeechat/components/BlogCoffeeChatSidebarCard';
import { getCounts, isSubscribed } from '@/features/interaction/api/interactions';
import SubscribeButton from '@/features/interaction/components/SubscribeButton';
import Sidebar from '@/features/publishing/components/blog/Sidebar';
import { Button } from '@/shared/ui/button';
import { getBlogLayoutData } from '../../../_composition/blog';
import { subscribeBlogForCoffeeChat } from '../../../_composition/coffeechat';
import { viewerOf } from '../../../_composition/viewer';

interface SidebarSlotProps {
  params: Promise<{
    blogSlug: string;
  }>;
}

export default async function SidebarSlot({ params }: SidebarSlotProps) {
  const { blogSlug } = await params;
  const decodedSlug = decodeURIComponent(blogSlug);
  const layout = await getBlogLayoutData(decodedSlug);
  if (!layout) {
    return null;
  }

  // 소유자 프로필 하단에 interaction의 구독 버튼(소유자인 경우 관리 바로가기 포함)을 조합합니다. (04-context-map, 조회 조합: 블로그 레이아웃)
  const { blog } = layout;
  const [{ viewer }, counts, coffeeChatSetting] = await Promise.all([
    viewerOf(blog.ownerId),
    getCounts({ blogIds: [blog.blogId] }),
    getBlogCoffeeChatSetting(blog.slug),
  ]);
  const subscribed = viewer === 'member' ? await isSubscribed(blog.slug) : false;

  const showCoffeeChatCard = viewer === 'owner' || Boolean(coffeeChatSetting?.enabled);

  return (
    <Sidebar
      blog={blog}
      owner={layout.owner}
      categories={layout.categories}
      middleSlot={
        showCoffeeChatCard ? (
          <BlogCoffeeChatSidebarCard
            blogSlug={blog.slug}
            blogTitle={blog.title}
            hostDisplayName={layout.owner?.displayName ?? blog.title}
            viewer={viewer}
            setting={coffeeChatSetting}
            initialSubscribed={subscribed}
            onSubscribeBlog={subscribeBlogForCoffeeChat}
          />
        ) : null
      }
      actions={
        <div className="flex flex-col items-center gap-3">
          <SubscribeButton
            blogSlug={blog.slug}
            viewer={viewer}
            initialSubscribed={subscribed}
            initialCount={counts.subscribers[blog.blogId] ?? 0}
          />
          {viewer === 'owner' && (
            <div className="grid w-full grid-cols-2 gap-2">
              <Button asChild variant="outline" size="sm" className="w-full text-xs">
                <Link href="/dashboard">
                  <LayoutDashboard className="h-3.5 w-3.5" />
                  블로그 관리
                </Link>
              </Button>
              <Button
                asChild
                size="sm"
                className="w-full bg-indigo-600 text-xs text-white hover:bg-indigo-700"
              >
                <Link href="/dashboard/posts/new">
                  <SquarePen className="h-3.5 w-3.5" />새 글 쓰기
                </Link>
              </Button>
            </div>
          )}
        </div>
      }
    />
  );
}
