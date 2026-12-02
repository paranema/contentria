import { ReactNode } from 'react';
import Image from 'next/image';
import Link from 'next/link';
import { FolderTree } from 'lucide-react';
import CategoryItem from './CategoryItem';
import { getHighResGoogleProfileImage } from '@/shared/lib/imageUtil';
import { buildCategoryTree } from '../../categoryTree';
import { BlogView, CategoryView } from '../../types';
import { Card, CardContent } from '@/shared/ui/card';

/** 회원의 공개 프로필에서 조합한 블로그 소유자 정보입니다. */
export interface BlogOwner {
  displayName: string;
  pictureUrl: string | null;
}

interface SidebarProps {
  blog: BlogView;
  owner: BlogOwner | null;
  categories: CategoryView[];
  /** 프로필 하단에 렌더링할 구독 버튼 또는 블로그 관리 액션 영역입니다. */
  actions?: ReactNode;
  /** 프로필 카드와 카테고리 카드 사이에 배치할 선택적 영역(예: 커피챗 카드)입니다. */
  middleSlot?: ReactNode;
}

export default function Sidebar({ blog, owner, categories, actions, middleSlot }: SidebarProps) {
  const profileImageUrl =
    getHighResGoogleProfileImage(owner?.pictureUrl ?? null, 192) ?? '/images/default-profile.png';
  const ownerName = owner?.displayName ?? blog.title;
  const blogDescription = blog.description?.trim() || '블로그에 오신 것을 환영합니다.';

  const categoryTree = buildCategoryTree(categories);

  return (
    <aside
      data-blog-sidebar
      className="mb-8 w-full shrink-0 lg:sticky lg:top-24 lg:mb-0 lg:max-h-[calc(100vh-8rem)] lg:w-72 lg:overflow-y-auto"
    >
      <Card className="mb-4">
        <CardContent className="flex flex-col items-center p-6 text-center">
          <Link
            href={`/@${blog.slug}`}
            className="relative mb-4 flex h-20 w-20 overflow-hidden rounded-full border border-gray-200 bg-gray-50 transition-opacity hover:opacity-90"
          >
            <Image
              src={profileImageUrl}
              alt={`${ownerName} 프로필`}
              fill
              style={{ objectFit: 'cover' }}
              sizes="80px"
              priority
            />
          </Link>

          <Link
            href={`/@${blog.slug}`}
            className="break-keep text-lg font-bold tracking-tight text-gray-900 transition-colors hover:text-indigo-600"
          >
            {blog.title}
          </Link>

          <p className="mt-0.5 text-xs font-medium text-gray-500">
            {ownerName !== blog.title ? `${ownerName} · ` : ''}@{blog.slug}
          </p>

          <p className="mt-3 break-keep text-sm leading-relaxed text-gray-600">{blogDescription}</p>

          {actions && <div className="mt-5 w-full">{actions}</div>}
        </CardContent>
      </Card>

      {middleSlot && <div className="mb-4">{middleSlot}</div>}

      {categories.length > 0 && (
        <Card>
          <CardContent className="p-4">
            <div className="mb-2.5 flex items-center gap-1.5 px-2 text-xs font-bold tracking-wider text-gray-500">
              <FolderTree className="h-3.5 w-3.5 text-gray-400" />
              <span>카테고리</span>
            </div>
            <ul className="space-y-0.5">
              {categoryTree.map((node) => (
                <CategoryItem key={node.id} category={node} blogSlug={blog.slug} />
              ))}
            </ul>
          </CardContent>
        </Card>
      )}
    </aside>
  );
}
