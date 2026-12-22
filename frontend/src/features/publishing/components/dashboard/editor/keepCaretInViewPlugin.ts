import { createActiveEditorSubscription$, realmPlugin } from '@mdxeditor/editor';
import { COMMAND_PRIORITY_LOW, SELECTION_CHANGE_COMMAND } from 'lexical';

/** 상단 고정 헤더(64px) + 스티키 툴바(~48px) + 여유 간격(24px)입니다. */
const TOP_SAFE_OFFSET = 136;
/** 하단 고정 액션 바(64px) + 여유 간격(48px)입니다. */
const BOTTOM_SAFE_OFFSET = 112;

export interface VerticalBounds {
  top: number;
  bottom: number;
}

/**
 * 커서가 상단 헤더·툴바와 하단 고정 액션 바 사이의 안전 영역을 벗어났을 때
 * 필요한 세로 스크롤 이동량(px)을 계산합니다. 안전 영역 안이면 0을 반환합니다.
 */
export function computeCaretScrollDelta(
  caret: VerticalBounds,
  viewportHeight: number,
  topOffset: number = TOP_SAFE_OFFSET,
  bottomOffset: number = BOTTOM_SAFE_OFFSET
): number {
  const safeBottom = viewportHeight - bottomOffset;
  if (safeBottom <= topOffset) {
    return 0;
  }

  if (caret.bottom > safeBottom) {
    return Math.ceil(caret.bottom - safeBottom);
  }

  if (caret.top < topOffset) {
    return Math.floor(caret.top - topOffset);
  }

  return 0;
}

/**
 * 현재 DOM 선택 영역(접힌 커서)의 화면 좌표를 구합니다.
 * 빈 문단(`<p><br></p>`)에서는 Range의 bounding rect가 0으로 반환되는 브라우저가 있어
 * 시작 컨테이너 요소의 좌표를 폴백으로 사용합니다.
 */
function measureCollapsedCaretRect(): VerticalBounds | null {
  const domSelection = window.getSelection();
  if (!domSelection || !domSelection.isCollapsed || domSelection.rangeCount === 0) {
    return null;
  }

  const range = domSelection.getRangeAt(0);
  const rect = range.getBoundingClientRect();
  if (rect.height > 0 || rect.top !== 0 || rect.bottom !== 0) {
    return { top: rect.top, bottom: rect.bottom };
  }

  const clientRect = range.getClientRects()[0];
  if (clientRect && (clientRect.height > 0 || clientRect.top !== 0 || clientRect.bottom !== 0)) {
    return { top: clientRect.top, bottom: clientRect.bottom };
  }

  const container = range.startContainer;
  const element =
    container.nodeType === Node.ELEMENT_NODE ? (container as Element) : container.parentElement;
  if (!element) {
    return null;
  }

  const elRect = element.getBoundingClientRect();
  if (elRect.height === 0 && elRect.top === 0 && elRect.bottom === 0) {
    return null;
  }
  return { top: elRect.top, bottom: elRect.bottom };
}

/**
 * 긴 글을 작성할 때 커서가 하단 고정 액션 바나 상단 툴바 뒤로 가려지지 않도록
 * 페이지 스크롤을 자동으로 따라 움직여 주는 플러그인입니다.
 */
export const keepCaretInViewPlugin = realmPlugin({
  init(realm) {
    realm.pub(createActiveEditorSubscription$, (editor) => {
      let rafId = 0;

      const scheduleScrollCheck = () => {
        if (typeof window === 'undefined') return;
        const rootElement = editor.getRootElement();
        if (!rootElement || !rootElement.contains(document.activeElement)) {
          return;
        }

        if (rafId) {
          window.cancelAnimationFrame(rafId);
        }
        rafId = window.requestAnimationFrame(() => {
          rafId = 0;
          if (!rootElement.contains(document.activeElement)) {
            return;
          }
          const caret = measureCollapsedCaretRect();
          if (!caret) return;

          const delta = computeCaretScrollDelta(caret, window.innerHeight);
          if (delta !== 0) {
            window.scrollBy({ top: delta, behavior: 'auto' });
          }
        });
      };

      const unregisterUpdate = editor.registerUpdateListener(({ dirtyElements, dirtyLeaves }) => {
        if (dirtyElements.size > 0 || dirtyLeaves.size > 0) {
          scheduleScrollCheck();
        }
      });

      const unregisterSelection = editor.registerCommand(
        SELECTION_CHANGE_COMMAND,
        () => {
          scheduleScrollCheck();
          return false;
        },
        COMMAND_PRIORITY_LOW
      );

      return () => {
        if (rafId) {
          window.cancelAnimationFrame(rafId);
        }
        unregisterUpdate();
        unregisterSelection();
      };
    });
  },
});
