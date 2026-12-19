import { describe, expect, it, vi } from 'vitest';
import {
  $createParagraphNode,
  $createTextNode,
  $getRoot,
  $getSelection,
  $isParagraphNode,
  $isRangeSelection,
  $isTextNode,
  createEditor,
} from 'lexical';
import { handleInlineCodeArrowRight } from './inlineCodeExitPlugin';

function createTestEditor() {
  return createEditor({
    namespace: 'inline-code-exit-test',
    onError: (error) => {
      throw error;
    },
  });
}

describe('handleInlineCodeArrowRight', () => {
  it('인라인 코드 끝에서 우측 화살표를 누르면 code 서식만 해제하고, 이후 입력은 일반 텍스트로 이어진다', () => {
    const editor = createTestEditor();
    const preventDefault = vi.fn();
    const event = {
      shiftKey: false,
      altKey: false,
      ctrlKey: false,
      metaKey: false,
      preventDefault,
    } as unknown as KeyboardEvent;

    editor.update(
      () => {
        const root = $getRoot();
        const paragraph = $createParagraphNode();
        const codeNode = $createTextNode('ㅁㄴㅇㄹ');
        codeNode.toggleFormat('code');
        paragraph.append(codeNode);
        root.append(paragraph);
        const selection = codeNode.selectEnd();
        // 브라우저 DOM에서는 커서가 code 노드 끝에 위치할 때 selection.format이 노드 포맷과 동기화됩니다.
        selection.setFormat(codeNode.getFormat());
      },
      { discrete: true }
    );

    editor.update(
      () => {
        const paragraph = $getRoot().getFirstChildOrThrow();

        // 1차 우측 화살표: 인라인 코드 서식 해제 및 기본 이동 차단
        const handledFirst = handleInlineCodeArrowRight(event);
        expect(handledFirst).toBe(true);
        expect(preventDefault).toHaveBeenCalledTimes(1);

        const selection = $getSelection();
        expect($isRangeSelection(selection)).toBe(true);
        if ($isRangeSelection(selection)) {
          expect(selection.hasFormat('code')).toBe(false);
          // 2차 우측 화살표: 이미 서식이 해제되었으므로 기본 이동(false) 위임
          expect(handleInlineCodeArrowRight(event)).toBe(false);

          // 서식 해제 상태에서 텍스트를 입력하면 일반 텍스트 노드로 이어서 작성된다
          selection.insertText(' 테스트');
        }

        expect($isParagraphNode(paragraph)).toBe(true);
        if ($isParagraphNode(paragraph)) {
          const children = paragraph.getChildren();
          expect(children).toHaveLength(2);
          expect($isTextNode(children[0]) && children[0].hasFormat('code')).toBe(true);
          expect($isTextNode(children[1]) && children[1].hasFormat('code')).toBe(false);
          expect(children[1].getTextContent()).toBe(' 테스트');
        }
      },
      { discrete: true }
    );
  });

  it('인라인 코드 중간에 커서가 있을 때는 기본 커서 이동을 유지한다', () => {
    const editor = createTestEditor();

    editor.update(
      () => {
        const root = $getRoot();
        const paragraph = $createParagraphNode();
        const codeNode = $createTextNode('ㅁㄴㅇㄹ');
        codeNode.toggleFormat('code');
        paragraph.append(codeNode);
        root.append(paragraph);
        codeNode.select(2, 2);

        expect(handleInlineCodeArrowRight(null)).toBe(false);
      },
      { discrete: true }
    );
  });

  it('Shift 등 보조 키와 함께 누르면 기본 선택 동작을 유지한다', () => {
    const editor = createTestEditor();
    const shiftEvent = {
      shiftKey: true,
      altKey: false,
      ctrlKey: false,
      metaKey: false,
      preventDefault: vi.fn(),
    } as unknown as KeyboardEvent;

    editor.update(
      () => {
        const root = $getRoot();
        const paragraph = $createParagraphNode();
        const codeNode = $createTextNode('ㅁㄴㅇㄹ');
        codeNode.toggleFormat('code');
        paragraph.append(codeNode);
        root.append(paragraph);
        codeNode.selectEnd();

        expect(handleInlineCodeArrowRight(shiftEvent)).toBe(false);
      },
      { discrete: true }
    );
  });
});
