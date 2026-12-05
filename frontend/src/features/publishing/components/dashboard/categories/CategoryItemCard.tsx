'use client';

import { EditableCategory } from './editableCategory';
import type { DraggableSyntheticListeners } from '@dnd-kit/core';
import {
  ChevronLeft,
  ChevronRight,
  CornerDownRight,
  Folder,
  GripVertical,
  MoreVertical,
  Plus,
  Trash2,
} from 'lucide-react';
import { useEffect, useRef } from 'react';
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/shared/ui/dropdown-menu';

interface CategoryItemCardProps {
  category: EditableCategory;
  /** 드래그 오버레이로 렌더링되는지 여부입니다. */
  isOverlay?: boolean;
  autoFocus?: boolean;
  canIndent?: boolean;
  canOutdent?: boolean;
  showAddSubCategoryButton?: boolean;
  onRemove?: (id: string) => void;
  onUpdateName?: (id: string, name: string) => void;
  onIndent?: (id: string) => void;
  onOutdent?: (id: string) => void;
  onAddSubCategory?: (parentId: string) => void;
  onInputFocusHandled?: () => void;
  dragHandleProps?: DraggableSyntheticListeners;
}

export default function CategoryItemCard({
  category,
  isOverlay,
  autoFocus,
  canIndent,
  canOutdent,
  showAddSubCategoryButton,
  onRemove,
  onUpdateName,
  onIndent,
  onOutdent,
  onAddSubCategory,
  onInputFocusHandled,
  dragHandleProps,
}: CategoryItemCardProps) {
  const inputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (autoFocus && inputRef.current) {
      inputRef.current.focus();
      inputRef.current.select();
      onInputFocusHandled?.();
    }
  }, [autoFocus, onInputFocusHandled]);

  const handleKeyDown = (e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.nativeEvent.isComposing) return;
    if (e.key === 'Enter' || e.key === 'Escape') {
      e.preventDefault();
      e.currentTarget.blur();
    }
  };

  return (
    <div
      className={`group mb-2 flex items-center gap-2 rounded-xl border bg-white px-3 py-2.5 transition-colors ${
        isOverlay
          ? 'scale-[1.02] border-indigo-400 shadow-lg ring-2 ring-indigo-500/30'
          : 'border-gray-200/90 hover:border-indigo-300'
      }`}
      style={{ marginLeft: isOverlay ? 0 : `${category.level * 32}px` }}
    >
      <div
        {...dragHandleProps}
        title="드래그해 순서 또는 계층 변경"
        className="cursor-grab rounded p-0.5 text-gray-300 transition-colors hover:bg-gray-100 hover:text-gray-600 active:cursor-grabbing"
      >
        <GripVertical size={18} />
      </div>

      {category.level > 0 ? (
        <CornerDownRight size={16} className="shrink-0 text-gray-400" />
      ) : (
        <Folder size={17} className="shrink-0 text-indigo-500" />
      )}

      {/* input의 기본 최소 너비로 인해 좁은 화면에서 행이 카드 밖으로 넘치는 현상을 방지합니다. */}
      <input
        ref={inputRef}
        value={category.name}
        onChange={(e) => onUpdateName?.(category.id, e.target.value)}
        onKeyDown={handleKeyDown}
        className="min-w-0 flex-1 rounded-lg bg-transparent px-2 py-1 text-sm font-medium text-gray-800 outline-none transition-colors hover:bg-gray-50 focus:bg-gray-50 focus:ring-2 focus:ring-indigo-500/40"
        placeholder="카테고리명을 입력하세요"
        readOnly={isOverlay}
      />

      {category.postCount > 0 && (
        <span className="shrink-0 rounded-full bg-gray-100 px-2 py-0.5 text-[11px] font-medium tabular-nums text-gray-500">
          글 {category.postCount}
        </span>
      )}

      <div className="flex shrink-0 items-center gap-0.5">
        {!isOverlay && (
          <>
            {/* 데스크톱에서는 항상 은은하게 표시하고 호버 시 강조하여 기능을 쉽게 발견할 수 있게 합니다. */}
            <div className="hidden items-center gap-0.5 transition-opacity md:flex md:opacity-55 md:group-hover:opacity-100">
              {showAddSubCategoryButton && (
                <button
                  type="button"
                  title="하위 카테고리 추가"
                  aria-label="하위 카테고리 추가"
                  onClick={() => onAddSubCategory?.(category.id)}
                  className="rounded-lg p-1.5 text-gray-400 transition-colors hover:bg-indigo-50 hover:text-indigo-600"
                >
                  <Plus size={16} />
                </button>
              )}

              <div className="mx-1 h-4 w-px bg-gray-200" />

              <button
                type="button"
                title="상위 카테고리로 내어쓰기"
                aria-label="상위 카테고리로 내어쓰기"
                onClick={() => onOutdent?.(category.id)}
                disabled={!canOutdent}
                className="rounded-lg p-1.5 text-gray-400 transition-colors hover:bg-indigo-50 hover:text-indigo-600 disabled:cursor-not-allowed disabled:opacity-25 disabled:hover:bg-transparent disabled:hover:text-gray-400"
              >
                <ChevronLeft size={16} />
              </button>
              <button
                type="button"
                title="하위 카테고리로 들여쓰기"
                aria-label="하위 카테고리로 들여쓰기"
                onClick={() => onIndent?.(category.id)}
                disabled={!canIndent}
                className="rounded-lg p-1.5 text-gray-400 transition-colors hover:bg-indigo-50 hover:text-indigo-600 disabled:cursor-not-allowed disabled:opacity-25 disabled:hover:bg-transparent disabled:hover:text-gray-400"
              >
                <ChevronRight size={16} />
              </button>

              <div className="mx-1 h-4 w-px bg-gray-200" />

              <button
                type="button"
                title={
                  category.postCount > 0
                    ? `작성된 글(${category.postCount}개)이 있어 삭제할 수 없습니다`
                    : '카테고리 삭제'
                }
                aria-label="카테고리 삭제"
                onClick={() => onRemove?.(category.id)}
                className="rounded-lg p-1.5 text-gray-400 transition-colors hover:bg-red-50 hover:text-red-600"
              >
                <Trash2 size={16} />
              </button>
            </div>

            {/* 모바일에서는 화면 폭이 좁으므로 더보기 메뉴로 제공합니다. */}
            <DropdownMenu modal={false}>
              <DropdownMenuTrigger asChild>
                <button
                  type="button"
                  className="rounded-lg p-1.5 text-gray-400 hover:bg-gray-100 hover:text-gray-700 md:hidden"
                  aria-label="카테고리 작업 메뉴"
                >
                  <MoreVertical size={18} />
                </button>
              </DropdownMenuTrigger>
              <DropdownMenuContent align="end" className="rounded-xl">
                {showAddSubCategoryButton && (
                  <DropdownMenuItem onSelect={() => onAddSubCategory?.(category.id)}>
                    <Plus size={16} className="mr-2" />
                    하위 카테고리 추가
                  </DropdownMenuItem>
                )}
                <DropdownMenuItem disabled={!canOutdent} onSelect={() => onOutdent?.(category.id)}>
                  <ChevronLeft size={16} className="mr-2" />한 단계 내어쓰기
                </DropdownMenuItem>
                <DropdownMenuItem disabled={!canIndent} onSelect={() => onIndent?.(category.id)}>
                  <ChevronRight size={16} className="mr-2" />한 단계 들여쓰기
                </DropdownMenuItem>
                <DropdownMenuSeparator />
                <DropdownMenuItem
                  onSelect={() => onRemove?.(category.id)}
                  className="text-red-600 focus:bg-red-50 focus:text-red-600"
                >
                  <Trash2 size={16} className="mr-2" />
                  삭제
                </DropdownMenuItem>
              </DropdownMenuContent>
            </DropdownMenu>
          </>
        )}
      </div>
    </div>
  );
}
