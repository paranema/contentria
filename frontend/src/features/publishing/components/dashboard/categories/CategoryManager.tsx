'use client';

import { Button } from '@/shared/ui/button';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/shared/ui/dialog';
import { EditableCategory, toEditable } from './editableCategory';
import {
  closestCorners,
  defaultDropAnimationSideEffects,
  DndContext,
  DragEndEvent,
  DragMoveEvent,
  DragOverEvent,
  DragOverlay,
  DragStartEvent,
  DropAnimation,
  KeyboardSensor,
  PointerSensor,
  useSensor,
  useSensors,
} from '@dnd-kit/core';
import {
  SortableContext,
  sortableKeyboardCoordinates,
  verticalListSortingStrategy,
} from '@dnd-kit/sortable';
import { AlertCircle, Check, FolderTree, Loader2, Plus, RotateCcw, Save } from 'lucide-react';
import { useCallback, useMemo, useState } from 'react';
import SortableItem from './SortableItem';
import CategoryItemCard from './CategoryItemCard';
import { editCategoryTreeAction } from '../../../api/categories';
import { publishingErrorMessage } from '../../../errors';
import { CategoryTreeView } from '../../../types';
import { v7 as uuidv7 } from 'uuid';

interface CategoryManagerProps {
  blogSlug: string;
  initialTree: CategoryTreeView;
}

const INDENT_DRAG_THRESHOLD = 24;

function serializeTree(list: EditableCategory[]): string {
  return JSON.stringify(
    list.map((item) => ({
      id: item.id,
      name: item.name,
      parentId: item.level === 0 ? null : item.parentId,
      level: item.level,
    }))
  );
}

export default function CategoryManager({ blogSlug, initialTree }: CategoryManagerProps) {
  const [savedItems, setSavedItems] = useState<EditableCategory[]>(() =>
    toEditable(initialTree.categories)
  );
  const [items, setItems] = useState<EditableCategory[]>(() => toEditable(initialTree.categories));
  // 불러온 시점의 트리 버전이며, 다른 변경사항과 충돌하면 저장이 거부됩니다.
  const [version, setVersion] = useState(initialTree.version);
  const [activeId, setActiveId] = useState<string | null>(null);
  const [overId, setOverId] = useState<string | null>(null);
  const [dragOffsetX, setDragOffsetX] = useState(0);
  const [isSaving, setIsSaving] = useState(false);
  const [newlyAddedId, setNewlyAddedId] = useState<string | null>(null);
  const [pendingDelete, setPendingDelete] = useState<EditableCategory | null>(null);
  const [feedback, setFeedback] = useState<{ kind: 'saved' | 'error'; message: string } | null>(
    null
  );

  const isDirty = useMemo(
    () => serializeTree(items) !== serializeTree(savedItems),
    [items, savedItems]
  );

  // 상위 카테고리(level 0)에 속한 하위 카테고리(level 1) ID 목록을 반환합니다.
  const getChildrenIds = (parentId: string, flattenedCategories: EditableCategory[]): string[] => {
    return flattenedCategories.filter((item) => item.parentId === parentId).map((item) => item.id);
  };

  const sortableItems = useMemo(() => {
    const activeItem = activeId ? items.find((item) => item.id === activeId) : null;

    if (activeItem && activeItem.level === 0) {
      const childrenIds = getChildrenIds(activeItem.id, items);
      return items.filter((item) => !childrenIds.includes(item.id)).map((item) => item.id);
    }

    return items.map((item) => item.id);
  }, [items, activeId]);

  // 단순 클릭과 구분하기 위해 5px 이상 이동했을 때만 드래그를 시작합니다.
  const sensors = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 5 } }),
    useSensor(KeyboardSensor, { coordinateGetter: sortableKeyboardCoordinates })
  );

  /** 현재 드래그 위치와 가로 이동량(delta.x)을 기준으로 드롭 시 예상 계층(0 또는 1)을 계산합니다. */
  const getProjectedDrop = useCallback(
    (
      draggedId: string,
      targetOverId: string,
      offsetX: number
    ): { level: number; parentId: string | null } => {
      const oldIndex = items.findIndex((item) => item.id === draggedId);
      const newIndex = items.findIndex((item) => item.id === targetOverId);
      if (oldIndex === -1 || newIndex === -1) {
        return { level: 0, parentId: null };
      }

      const activeItem = items[oldIndex];
      const childrenIds = activeItem.level === 0 ? getChildrenIds(activeItem.id, items) : [];

      // 하위 카테고리를 이미 가진 상위 카테고리는 2단계 제한 때문에 항상 최상위(level 0)를 유지합니다.
      if (childrenIds.length > 0) {
        return { level: 0, parentId: null };
      }

      const isMovingDown = oldIndex < newIndex;
      const withoutActive = items.filter((item) => item.id !== draggedId);
      let insertIndex = withoutActive.findIndex((item) => item.id === targetOverId);
      if (isMovingDown) {
        insertIndex++;
      }
      if (insertIndex < 0) {
        insertIndex = withoutActive.length;
      }

      const prevItem = insertIndex > 0 ? withoutActive[insertIndex - 1] : null;
      if (!prevItem) {
        return { level: 0, parentId: null };
      }

      const parentCandidateId = prevItem.level === 0 ? prevItem.id : prevItem.parentId;

      if (activeItem.level === 0) {
        // 오른쪽으로 충분히 끌거나 기존 하위 카테고리 아래로 놓으면 하위 계층(level 1)으로 편입합니다.
        if (
          parentCandidateId &&
          (offsetX >= INDENT_DRAG_THRESHOLD ||
            (prevItem.level === 1 && offsetX > -INDENT_DRAG_THRESHOLD))
        ) {
          return { level: 1, parentId: parentCandidateId };
        }
        return { level: 0, parentId: null };
      }

      // 하위 카테고리(level 1)를 왼쪽으로 충분히 끌면 최상위(level 0)로 승격합니다.
      if (offsetX <= -INDENT_DRAG_THRESHOLD) {
        return { level: 0, parentId: null };
      }
      return { level: 1, parentId: parentCandidateId };
    },
    [items]
  );

  const projectedLevel = useMemo(() => {
    if (!activeId || !overId) return 0;
    return getProjectedDrop(activeId, overId, dragOffsetX).level;
  }, [activeId, overId, dragOffsetX, getProjectedDrop]);

  // 드래그 중인 항목의 이동 방향에 따라 드롭 표시선을 항목 위나 아래에 표시합니다.
  const getIndicatorSide = (itemId: string, itemIndex: number): 'top' | 'bottom' | null => {
    if (!activeId || !overId || itemId !== overId) {
      return null;
    }

    const activeIndex = items.findIndex((item) => item.id === activeId);
    if (activeIndex < itemIndex) {
      return 'bottom';
    }
    return 'top';
  };

  const isChildOfActive = (itemId: string) => {
    if (!activeId) return false;
    const activeItem = items.find((item) => item.id === activeId);
    return (
      activeItem?.level === 0 && items.find((item) => item.id === itemId)?.parentId === activeId
    );
  };

  const handleDragStart = (event: DragStartEvent) => {
    setActiveId(event.active.id as string);
    setDragOffsetX(0);
    setFeedback(null);
  };

  const handleDragMove = (event: DragMoveEvent) => {
    setDragOffsetX(event.delta.x);
  };

  const handleDragOver = (event: DragOverEvent) => {
    setOverId((event.over?.id as string) || null);
  };

  const handleDragEnd = (event: DragEndEvent) => {
    const { active, over, delta } = event;
    setActiveId(null);
    setOverId(null);
    setDragOffsetX(0);

    if (!over) {
      return;
    }

    const activeItemId = active.id as string;
    const overItemId = over.id as string;
    const oldIndex = items.findIndex((item) => item.id === activeItemId);
    const newIndex = items.findIndex((item) => item.id === overItemId);
    if (oldIndex === -1 || newIndex === -1) return;

    const activeItem = items[oldIndex];
    const childrenIds = activeItem.level === 0 ? getChildrenIds(activeItem.id, items) : [];

    // 제자리에서 가로로만 드래그한 경우 계층(들여쓰기/내어쓰기) 전환을 지원합니다.
    if (activeItemId === overItemId) {
      if (childrenIds.length > 0) return;
      if (activeItem.level === 0 && delta.x >= INDENT_DRAG_THRESHOLD && oldIndex > 0) {
        handleIndent(activeItemId);
      } else if (activeItem.level === 1 && delta.x <= -INDENT_DRAG_THRESHOLD) {
        handleOutdent(activeItemId);
      }
      return;
    }

    const isMovingDown = oldIndex < newIndex;
    let newList = [...items];

    if (activeItem.level === 0 && childrenIds.length > 0) {
      // 자식이 있는 상위 카테고리는 자식들과 함께 블록째 이동합니다.
      const movingIds = [activeItem.id, ...childrenIds];
      const remainingList = newList.filter((item) => !movingIds.includes(item.id));
      const movingBlock = items.filter((item) => movingIds.includes(item.id));

      let targetIndex = remainingList.findIndex((item) => item.id === overItemId);
      if (isMovingDown) {
        targetIndex++;
      }
      if (targetIndex < 0) {
        targetIndex = remainingList.length;
      }

      newList = [
        ...remainingList.slice(0, targetIndex),
        ...movingBlock,
        ...remainingList.slice(targetIndex),
      ];
    } else {
      const projected = getProjectedDrop(activeItemId, overItemId, delta.x);
      const [movedItem] = newList.splice(oldIndex, 1);
      let targetIndex = newList.findIndex((item) => item.id === overItemId);
      if (isMovingDown) {
        targetIndex++;
      }
      if (targetIndex < 0) {
        targetIndex = newList.length;
      }

      newList.splice(targetIndex, 0, {
        ...movedItem,
        level: projected.level,
        parentId: projected.level === 1 ? projected.parentId : null,
      });
    }

    setItems(newList);
  };

  const handleDragCancel = () => {
    setActiveId(null);
    setOverId(null);
    setDragOffsetX(0);
  };

  const handleIndent = (id: string) => {
    setFeedback(null);
    const index = items.findIndex((item) => item.id === id);
    if (index <= 0) return;

    const currentItem = items[index];
    const prevItem = items[index - 1];

    if (currentItem.level !== 0 || getChildrenIds(id, items).length > 0) {
      setFeedback({ kind: 'error', message: '카테고리는 최대 2단계까지만 중첩할 수 있습니다.' });
      return;
    }

    const newParentId = prevItem.level === 0 ? prevItem.id : prevItem.parentId;
    if (!newParentId) {
      setFeedback({ kind: 'error', message: '더 이상 들여쓰기할 수 없습니다.' });
      return;
    }

    setItems((prevItems) =>
      prevItems.map((item) =>
        item.id === id ? { ...item, level: 1, parentId: newParentId } : item
      )
    );
  };

  const handleOutdent = (id: string) => {
    setFeedback(null);
    const currentItem = items.find((item) => item.id === id);
    if (currentItem?.level !== 1) return;

    setItems((prevItems) =>
      prevItems.map((item) => (item.id === id ? { ...item, level: 0, parentId: null } : item))
    );
  };

  const handleUpdateName = (id: string, newName: string) => {
    if (feedback?.kind === 'error') setFeedback(null);
    setItems((prev) => prev.map((item) => (item.id === id ? { ...item, name: newName } : item)));
  };

  const handleRemove = (id: string) => {
    setFeedback(null);
    const targetItem = items.find((item) => item.id === id);
    if (!targetItem) return;

    if (getChildrenIds(id, items).length > 0) {
      setFeedback({
        kind: 'error',
        message:
          '하위 카테고리가 있는 카테고리는 삭제할 수 없습니다. 하위 카테고리를 먼저 삭제해 주세요.',
      });
      return;
    }

    if (targetItem.postCount > 0) {
      setFeedback({
        kind: 'error',
        message: `'${targetItem.name}' 카테고리에 작성된 글(${targetItem.postCount}개)이 있어 삭제할 수 없습니다. 게시글의 카테고리를 먼저 변경해 주세요.`,
      });
      return;
    }

    setPendingDelete(targetItem);
  };

  const confirmRemove = () => {
    if (!pendingDelete) return;
    setItems((prev) => prev.filter((item) => item.id !== pendingDelete.id));
    setPendingDelete(null);
  };

  const handleReset = () => {
    setItems(savedItems);
    setFeedback(null);
  };

  const handleSave = async () => {
    const hasEmptyName = items.some((item) => !item.name.trim());
    if (hasEmptyName) {
      setFeedback({ kind: 'error', message: '비어 있는 카테고리 이름을 입력해 주세요.' });
      return;
    }

    setFeedback(null);
    setIsSaving(true);

    try {
      // 목록 순서대로 전체 트리를 전송하며, 새 항목은 임시 ID를 key로 사용해 부모-자식 관계를 연결합니다.
      const result = await editCategoryTreeAction(blogSlug, {
        version,
        categories: items.map((item) => ({
          key: item.id,
          name: item.name.trim(),
          parentKey: item.level === 0 ? null : item.parentId,
        })),
      });
      if (!result.success) {
        setFeedback({
          kind: 'error',
          message:
            publishingErrorMessage(result.error) ?? '저장에 실패했습니다. 다시 시도해 주세요.',
        });
        return;
      }
      // 서버에서 확정된 실제 ID와 슬러그 및 새 버전으로 상태를 갱신합니다.
      const nextItems = toEditable(result.data.categories);
      setSavedItems(nextItems);
      setItems(nextItems);
      setVersion(result.data.version);
      setFeedback({ kind: 'saved', message: '카테고리 변경사항이 저장되었습니다.' });
    } finally {
      setIsSaving(false);
    }
  };

  const handleAddCategory = () => {
    setFeedback(null);
    const id = uuidv7();
    const newCategory: EditableCategory = {
      id,
      name: '새 카테고리',
      slug: '',
      parentId: null,
      level: 0,
      postCount: 0,
    };
    setItems((prev) => [...prev, newCategory]);
    setNewlyAddedId(id);
  };

  const handleAddSubCategory = (parentId: string) => {
    setFeedback(null);
    const parentIndex = items.findIndex((item) => item.id === parentId);
    if (parentIndex === -1) return;

    let insertIndex = parentIndex + 1;
    while (insertIndex < items.length && items[insertIndex].parentId === parentId) {
      insertIndex++;
    }

    const id = uuidv7();
    const newCategory: EditableCategory = {
      id,
      name: '새 하위 카테고리',
      slug: '',
      parentId,
      level: 1,
      postCount: 0,
    };

    const newItems = [...items];
    newItems.splice(insertIndex, 0, newCategory);
    setItems(newItems);
    setNewlyAddedId(id);
  };

  const clearNewlyAdded = useCallback(() => setNewlyAddedId(null), []);

  const renderDragOverlay = () => {
    if (!activeId) return null;

    const activeItem = items.find((item) => item.id === activeId);
    if (!activeItem) return null;

    const children =
      activeItem.level === 0 ? items.filter((item) => item.parentId === activeId) : [];

    return (
      <div className="flex flex-col gap-0">
        <CategoryItemCard category={activeItem} isOverlay />
        {children.map((child) => (
          <div key={child.id} style={{ marginLeft: '32px' }}>
            <CategoryItemCard category={child} isOverlay />
          </div>
        ))}
      </div>
    );
  };

  const dropAnimation: DropAnimation = {
    sideEffects: defaultDropAnimationSideEffects({
      styles: {
        active: { opacity: '0.4' },
      },
    }),
  };

  return (
    <div className="flex flex-col gap-4">
      {/* 상단 액션 바 */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <Button type="button" variant="outline" onClick={handleAddCategory} className="rounded-xl">
          <Plus size={16} />
          카테고리 추가
        </Button>

        <div className="flex items-center gap-2">
          {isDirty && (
            <span className="hidden text-xs font-medium text-amber-600 sm:inline">
              저장되지 않은 변경사항이 있습니다
            </span>
          )}
          <Button
            type="button"
            variant="ghost"
            size="sm"
            onClick={handleReset}
            disabled={!isDirty || isSaving}
            className="rounded-xl text-gray-500"
          >
            <RotateCcw size={15} />
            되돌리기
          </Button>
          <Button
            type="button"
            onClick={handleSave}
            disabled={!isDirty || isSaving}
            className="rounded-xl bg-indigo-600 hover:bg-indigo-700"
          >
            {isSaving ? <Loader2 size={15} className="animate-spin" /> : <Save size={15} />}
            {isSaving ? '저장 중...' : '변경사항 저장'}
          </Button>
        </div>
      </div>

      {/* 인라인 상태 피드백 */}
      {feedback && (
        <div
          role={feedback.kind === 'error' ? 'alert' : 'status'}
          className={`flex items-center gap-2 rounded-xl border px-3.5 py-2.5 text-xs font-medium ${
            feedback.kind === 'saved'
              ? 'border-emerald-200 bg-emerald-50 text-emerald-700'
              : 'border-red-200 bg-red-50 text-red-700'
          }`}
        >
          {feedback.kind === 'saved' ? (
            <Check size={15} className="shrink-0" />
          ) : (
            <AlertCircle size={15} className="shrink-0" />
          )}
          <span>{feedback.message}</span>
        </div>
      )}

      {/* 카테고리 트리 목록 */}
      <div className="min-h-[280px] rounded-2xl border border-gray-200 bg-gray-50/70 p-4">
        <DndContext
          sensors={sensors}
          collisionDetection={closestCorners}
          onDragStart={handleDragStart}
          onDragMove={handleDragMove}
          onDragOver={handleDragOver}
          onDragEnd={handleDragEnd}
          onDragCancel={handleDragCancel}
        >
          <SortableContext items={sortableItems} strategy={verticalListSortingStrategy}>
            {items.length === 0 ? (
              <div className="flex flex-col items-center justify-center py-14 text-center">
                <div className="mb-3 flex h-11 w-11 items-center justify-center rounded-full bg-indigo-50 text-indigo-600">
                  <FolderTree className="h-5 w-5" />
                </div>
                <p className="text-sm font-semibold text-gray-800">아직 카테고리가 없습니다</p>
                <p className="mt-1 text-xs text-gray-500">
                  상단의 &lsquo;카테고리 추가&rsquo; 버튼으로 블로그 분류를 만들어 보세요.
                </p>
              </div>
            ) : (
              items.map((item, index) => {
                const prevItemLevel = index > 0 ? items[index - 1].level : -1;
                const hasChildren = item.level === 0 && getChildrenIds(item.id, items).length > 0;
                const isDraggingCurrent = activeId === item.id || isChildOfActive(item.id);
                const side = getIndicatorSide(item.id, index);

                return (
                  <SortableItem
                    key={item.id}
                    category={item}
                    isFirst={index === 0}
                    prevItemLevel={prevItemLevel}
                    hasChildren={hasChildren}
                    autoFocus={newlyAddedId === item.id}
                    isDraggingCurrent={isDraggingCurrent}
                    indicatorSide={side}
                    indicatorLevel={side ? projectedLevel : 0}
                    onRemove={handleRemove}
                    onUpdateName={handleUpdateName}
                    onIndent={handleIndent}
                    onOutdent={handleOutdent}
                    onAddSubCategory={handleAddSubCategory}
                    onInputFocusHandled={clearNewlyAdded}
                  />
                );
              })
            )}
          </SortableContext>

          <DragOverlay dropAnimation={dropAnimation}>{renderDragOverlay()}</DragOverlay>
        </DndContext>
      </div>

      <p className="text-xs text-gray-500">
        항목을 위아래로 드래그해 순서를 바꾸고, 오른쪽으로 끌어 하위 카테고리(최대 2단계)로 넣거나
        화살표 버튼으로 계층을 조정할 수 있습니다. 편집 후 &lsquo;변경사항 저장&rsquo;을 눌러
        반영합니다.
      </p>

      {/* 삭제 확인 다이얼로그 */}
      <Dialog
        open={pendingDelete !== null}
        onOpenChange={(open) => {
          if (!open) setPendingDelete(null);
        }}
      >
        <DialogContent className="sm:max-w-sm">
          <DialogHeader>
            <DialogTitle>카테고리를 삭제하시겠습니까?</DialogTitle>
            <DialogDescription className="break-keep">
              &lsquo;{pendingDelete?.name}&rsquo; 카테고리를 목록에서 제거합니다. 상단의
              &lsquo;변경사항 저장&rsquo;을 누르면 최종 반영됩니다.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter className="mt-2">
            <Button type="button" variant="outline" onClick={() => setPendingDelete(null)}>
              취소
            </Button>
            <Button type="button" variant="destructive" onClick={confirmRemove}>
              삭제
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
