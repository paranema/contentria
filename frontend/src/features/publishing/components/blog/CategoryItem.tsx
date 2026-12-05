'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { ChevronDown, ChevronRight } from 'lucide-react';
import { ALL_POSTS_ID, CategoryTreeNode } from '../../categoryTree';
import { useSearchParams } from 'next/navigation';

interface CategoryItemProps {
  category: CategoryTreeNode;
  blogSlug: string;
}

function hasActiveDescendant(node: CategoryTreeNode, activeSlug: string | null): boolean {
  if (!activeSlug) return false;
  return node.children.some(
    (child) => child.slug === activeSlug || hasActiveDescendant(child, activeSlug)
  );
}

export default function CategoryItem({ category, blogSlug }: CategoryItemProps) {
  const searchParams = useSearchParams();
  const currentCategorySlug = searchParams.get('category');

  const hasChildren = category.children && category.children.length > 0;
  const childActive = hasActiveDescendant(category, currentCategorySlug);
  const [isExpanded, setIsExpanded] = useState(childActive);

  useEffect(() => {
    if (childActive) {
      setIsExpanded(true);
    }
  }, [childActive]);

  const isAllPosts = category.id === ALL_POSTS_ID;
  const isActive = isAllPosts ? !currentCategorySlug : currentCategorySlug === category.slug;
  const href = isAllPosts
    ? `/@${blogSlug}`
    : `/@${blogSlug}?category=${encodeURIComponent(category.slug)}`;

  return (
    <li className="text-sm">
      <div
        className={`group flex items-center justify-between rounded-lg px-2.5 py-1.5 transition-colors ${
          isActive
            ? 'bg-indigo-50/90 text-indigo-600'
            : 'text-gray-700 hover:bg-gray-100 hover:text-gray-900'
        }`}
      >
        <Link href={href} prefetch={false} className="flex min-w-0 flex-1 items-center">
          <span className={`truncate ${isActive ? 'font-semibold' : 'font-medium'}`}>
            {category.name}
          </span>
        </Link>

        {hasChildren && (
          <button
            type="button"
            onClick={(e) => {
              e.preventDefault();
              setIsExpanded((prev) => !prev);
            }}
            className="ml-1 shrink-0 rounded p-0.5 text-gray-400 transition-colors hover:bg-gray-200/70 hover:text-gray-800 focus:outline-none"
            aria-label={`${category.name} 하위 카테고리 ${isExpanded ? '접기' : '펴기'}`}
          >
            {isExpanded ? <ChevronDown size={15} /> : <ChevronRight size={15} />}
          </button>
        )}
      </div>

      {hasChildren && isExpanded && (
        <ul className="ml-3.5 mt-0.5 space-y-0.5 border-l border-gray-200 pl-2.5">
          {category.children.map((childCategory) => (
            <CategoryItem key={childCategory.id} category={childCategory} blogSlug={blogSlug} />
          ))}
        </ul>
      )}
    </li>
  );
}
