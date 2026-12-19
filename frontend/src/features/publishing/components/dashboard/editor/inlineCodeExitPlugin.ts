import { createActiveEditorSubscription$, realmPlugin } from '@mdxeditor/editor';
import {
  $getSelection,
  $isRangeSelection,
  $isTextNode,
  COMMAND_PRIORITY_HIGH,
  KEY_ARROW_RIGHT_COMMAND,
} from 'lexical';

/**
 * 인라인 코드 텍스트 노드의 끝에서 우측 화살표(→)를 눌렀을 때
 * 다음 줄로 넘어가지 않고 인라인 코드 서식만 해제합니다.
 * 이미 서식이 해제된 상태에서 한 번 더 누르면 기본 커서 이동을 그대로 수행합니다.
 */
export function handleInlineCodeArrowRight(event: KeyboardEvent | null): boolean {
  if (event?.shiftKey || event?.altKey || event?.ctrlKey || event?.metaKey) {
    return false;
  }

  const selection = $getSelection();
  if (!$isRangeSelection(selection) || !selection.isCollapsed()) {
    return false;
  }

  if (!selection.hasFormat('code')) {
    return false;
  }

  const anchorNode = selection.anchor.getNode();
  if (!$isTextNode(anchorNode) || !anchorNode.hasFormat('code')) {
    return false;
  }

  if (selection.anchor.offset !== anchorNode.getTextContentSize()) {
    return false;
  }

  const nextSibling = anchorNode.getNextSibling();
  if ($isTextNode(nextSibling) && nextSibling.hasFormat('code')) {
    return false;
  }

  event?.preventDefault();
  selection.toggleFormat('code');
  return true;
}

/**
 * 인라인 코드 끝에서 우측 화살표(→) 키로 인라인 코드 서식을 빠져나올 수 있게 하는 플러그인입니다.
 */
export const inlineCodeExitPlugin = realmPlugin({
  init(realm) {
    realm.pub(createActiveEditorSubscription$, (editor) =>
      editor.registerCommand(
        KEY_ARROW_RIGHT_COMMAND,
        handleInlineCodeArrowRight,
        COMMAND_PRIORITY_HIGH
      )
    );
  },
});
