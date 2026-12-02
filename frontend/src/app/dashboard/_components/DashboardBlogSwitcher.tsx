'use client';

import { useEffect, useRef, useState, useTransition } from 'react';
import Link from 'next/link';
import { usePathname, useRouter } from 'next/navigation';
import { ArrowUpRight, BookOpen, Check, ChevronsUpDown, Loader2, Plus } from 'lucide-react';
import { selectActiveBlogAction } from '@/features/publishing/api/blogs';
import { BlogView, MAX_BLOGS_PER_MEMBER } from '@/features/publishing/types';

interface DashboardBlogSwitcherProps {
  blogs: BlogView[];
  activeBlog: BlogView;
  onNavigate?: () => void;
}

/**
 * 보유 중인 블로그(최대 3개) 사이를 즉시 전환하고 추가 블로그 개설 화면으로 진입하는 스위처입니다.
 */
export default function DashboardBlogSwitcher({
  blogs,
  activeBlog,
  onNavigate,
}: DashboardBlogSwitcherProps) {
  const router = useRouter();
  const pathname = usePathname();
  const containerRef = useRef<HTMLDivElement>(null);
  const [open, setOpen] = useState(false);
  const [isPending, startTransition] = useTransition();

  const canCreateMore = blogs.length < MAX_BLOGS_PER_MEMBER;
  const isWelcomePage = pathname === '/dashboard/welcome';

  useEffect(() => {
    if (!open) return;

    const handleClickOutside = (event: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(event.target as Node)) {
        setOpen(false);
      }
    };
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setOpen(false);
      }
    };

    document.addEventListener('mousedown', handleClickOutside);
    document.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, [open]);

  const handleSelectBlog = (target: BlogView) => {
    setOpen(false);
    if (target.slug === activeBlog.slug) {
      if (isWelcomePage) {
        router.push('/dashboard');
      }
      onNavigate?.();
      return;
    }

    startTransition(async () => {
      const result = await selectActiveBlogAction(target.slug);
      if (!result.success) return;
      if (isWelcomePage) {
        router.push('/dashboard');
      } else {
        router.refresh();
      }
      onNavigate?.();
    });
  };

  return (
    <div ref={containerRef} className="relative px-2 pb-1.5">
      <button
        type="button"
        onClick={() => setOpen((prev) => !prev)}
        disabled={isPending}
        aria-expanded={open}
        aria-haspopup="listbox"
        className={`flex w-full items-center justify-between gap-2 rounded-xl border px-2.5 py-2 text-left transition-colors ${
          open
            ? 'border-indigo-300 bg-indigo-50/40'
            : 'border-gray-200/90 bg-gray-50/70 hover:border-indigo-200 hover:bg-indigo-50/30'
        }`}
      >
        <div className="flex min-w-0 items-center gap-2.5">
          <div className="shadow-2xs flex h-7 w-7 shrink-0 items-center justify-center rounded-lg border border-gray-200/80 bg-white text-indigo-600">
            <BookOpen className="h-3.5 w-3.5" />
          </div>
          <div className="min-w-0">
            <p className="truncate text-xs font-bold text-gray-900">{activeBlog.title}</p>
            <p className="truncate font-mono text-[11px] text-gray-500">@{activeBlog.slug}</p>
          </div>
        </div>

        {isPending ? (
          <Loader2 className="h-4 w-4 shrink-0 animate-spin text-indigo-600" />
        ) : (
          <ChevronsUpDown className="h-4 w-4 shrink-0 text-gray-400" />
        )}
      </button>

      {open && (
        <div
          role="listbox"
          aria-label="운영할 블로그 선택"
          className="absolute left-2 right-2 top-full z-40 mt-1.5 overflow-hidden rounded-xl border border-gray-200 bg-white p-1.5 shadow-lg duration-150 animate-in fade-in-0 zoom-in-95"
        >
          <div className="space-y-0.5">
            {blogs.map((item) => {
              const selected = item.blogId === activeBlog.blogId;
              return (
                <div
                  key={item.blogId}
                  className={`flex items-center gap-1 rounded-lg pr-1 transition-colors ${
                    selected ? 'bg-indigo-50/60' : 'hover:bg-gray-50'
                  }`}
                >
                  <button
                    type="button"
                    role="option"
                    aria-selected={selected}
                    onClick={() => handleSelectBlog(item)}
                    className="flex min-w-0 flex-1 items-center gap-2 px-2 py-1.5 text-left"
                  >
                    <span className="flex h-4 w-4 shrink-0 items-center justify-center text-indigo-600">
                      {selected && <Check className="h-3.5 w-3.5" />}
                    </span>
                    <span className="min-w-0 flex-1">
                      <span
                        className={`block truncate text-xs ${
                          selected ? 'font-bold text-indigo-700' : 'font-medium text-gray-800'
                        }`}
                      >
                        {item.title}
                      </span>
                      <span className="block truncate font-mono text-[10px] text-gray-400">
                        @{item.slug}
                      </span>
                    </span>
                  </button>

                  <Link
                    href={`/@${item.slug}`}
                    target="_blank"
                    onClick={() => setOpen(false)}
                    title={`@${item.slug} 공개 페이지 열기`}
                    className="rounded-md p-1.5 text-gray-400 transition-colors hover:bg-white hover:text-indigo-600"
                  >
                    <ArrowUpRight className="h-3.5 w-3.5" />
                  </Link>
                </div>
              );
            })}
          </div>

          <div className="mt-1 border-t border-gray-100 pt-1">
            {canCreateMore ? (
              <Link
                href="/dashboard/welcome"
                onClick={() => {
                  setOpen(false);
                  onNavigate?.();
                }}
                className={`flex items-center justify-between rounded-lg px-2.5 py-2 text-xs font-semibold transition-colors ${
                  isWelcomePage
                    ? 'bg-indigo-50 text-indigo-700'
                    : 'text-indigo-600 hover:bg-indigo-50/70'
                }`}
              >
                <span className="flex items-center gap-1.5">
                  <Plus className="h-3.5 w-3.5" />
                  <span>새 블로그 추가 개설</span>
                </span>
                <span className="font-mono text-[10px] font-medium text-indigo-500">
                  {blogs.length}/{MAX_BLOGS_PER_MEMBER}
                </span>
              </Link>
            ) : (
              <p className="px-2.5 py-1.5 text-[11px] text-gray-400">
                최대 {MAX_BLOGS_PER_MEMBER}개 블로그 운영 중 ({blogs.length}/{MAX_BLOGS_PER_MEMBER})
              </p>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
