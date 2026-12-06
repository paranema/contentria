import type { PhrasingContent, Root, RootContent } from 'mdast';
import { visit } from 'unist-util-visit';

const ADMONITION_TYPES = new Set(['note', 'tip', 'info', 'caution', 'warning', 'danger']);

interface DirectiveNode {
  type: 'containerDirective' | 'leafDirective' | 'textDirective';
  name: string;
  children?: unknown[];
  data?: Record<string, unknown>;
  position?: {
    start?: { offset?: number };
    end?: { offset?: number };
  };
}

interface SourceFile {
  value?: unknown;
}

function rawDirectiveSlice(node: DirectiveNode, file?: SourceFile): string | null {
  const source = typeof file?.value === 'string' ? file.value : null;
  const start = node.position?.start?.offset;
  const end = node.position?.end?.offset;
  if (source === null || start === undefined || end === undefined) {
    return null;
  }
  return source.slice(start, end);
}

/**
 * remark-directive가 파싱한 노드 중 지원되는 알림 상자(:::note 등 containerDirective)만
 * admonition HTML 노드로 변환하고, 일반 본문의 콜론 표현(예: 1:1, 14:30, key:value)이
 * textDirective/leafDirective로 오파싱되어 깨지지 않도록 원문 텍스트로 복원합니다.
 */
export function remarkAdmonitions() {
  return (tree: Root, file?: SourceFile) => {
    visit(tree, (node, index, parent) => {
      if (
        node.type !== 'containerDirective' &&
        node.type !== 'leafDirective' &&
        node.type !== 'textDirective'
      ) {
        return;
      }

      const directive = node as unknown as DirectiveNode;

      if (directive.type === 'containerDirective' && ADMONITION_TYPES.has(directive.name)) {
        const data = directive.data || (directive.data = {});
        data.hName = 'div';
        data.hProperties = {
          className: `admonition admonition-${directive.name}`,
        };
        return;
      }

      if (!parent || index === undefined || !('children' in parent)) {
        return;
      }

      const raw = rawDirectiveSlice(directive, file);

      if (directive.type === 'textDirective') {
        const replacement: PhrasingContent[] =
          raw !== null
            ? [{ type: 'text', value: raw }]
            : [
                { type: 'text', value: `:${directive.name}` },
                ...((directive.children as PhrasingContent[]) ?? []),
              ];
        parent.children.splice(index, 1, ...(replacement as never[]));
        return index + replacement.length;
      }

      if (directive.type === 'leafDirective') {
        const textValue = raw ?? `::${directive.name}`;
        const replacement: RootContent = {
          type: 'paragraph',
          children: [{ type: 'text', value: textValue }],
        };
        parent.children.splice(index, 1, replacement as never);
        return index + 1;
      }

      const children = (directive.children as RootContent[]) ?? [];
      if (children.length > 0) {
        parent.children.splice(index, 1, ...(children as never[]));
        return index;
      }

      if (raw !== null) {
        parent.children.splice(index, 1, {
          type: 'paragraph',
          children: [{ type: 'text', value: raw }],
        } as never);
        return index + 1;
      }
    });
  };
}
