import type { Nodes, Parent } from 'mdast';
import remarkDirective from 'remark-directive';
import remarkGfm from 'remark-gfm';
import remarkParse from 'remark-parse';
import { unified } from 'unified';
import { visit } from 'unist-util-visit';
import { remarkAdmonitions } from './remarkAdmonitions';
import { formatPostSummary, POST_SUMMARY_DERIVED_LENGTH, truncateSummaryCleanly } from './summary';

const BLOCK_TYPES = new Set([
  'paragraph',
  'heading',
  'listItem',
  'tableCell',
  'blockquote',
  'containerDirective',
  'leafDirective',
]);

const IGNORED_TYPES = new Set(['code', 'html', 'image', 'imageReference', 'definition', 'yaml']);

export const OWN_MEDIA_IMAGE_PATTERN =
  /^https?:\/\/\S+\/images\/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\.(?:jpg|jpeg|png|webp|gif)$/i;

function collectVisibleProse(node: Nodes, chunks: string[]): void {
  if (IGNORED_TYPES.has(node.type)) {
    return;
  }

  if (node.type === 'text' || node.type === 'inlineCode') {
    chunks.push(node.value);
    return;
  }

  if (node.type === 'break') {
    chunks.push(' ');
    return;
  }

  if ('children' in node && Array.isArray((node as Parent).children)) {
    for (const child of (node as Parent).children) {
      collectVisibleProse(child as Nodes, chunks);
    }
    if (BLOCK_TYPES.has(node.type)) {
      chunks.push(' ');
    }
  }
}

/**
 * 출간 모달에서 자동 추출 요약 미리보기를 보여주기 위해 마크다운 본문에서 순수 산문만 추출합니다.
 * 백엔드 `CommonmarkPlainText` 및 `PostSummaries`와 동일하게 이미지·코드 블록·원시 HTML·콜아웃 기호는 제외합니다.
 */
export function deriveSummaryFromMarkdown(markdown: string): string {
  if (!markdown.trim()) return '';

  const processor = unified()
    .use(remarkParse)
    .use(remarkGfm)
    .use(remarkDirective)
    .use(remarkAdmonitions);
  const tree = processor.runSync(processor.parse(markdown), markdown) as Nodes;
  const chunks: string[] = [];
  collectVisibleProse(tree, chunks);

  const plain = formatPostSummary(chunks.join(''));
  return truncateSummaryCleanly(plain, POST_SUMMARY_DERIVED_LENGTH);
}

/**
 * 마크다운 본문에 삽입된 이미지 중 대표 썸네일로 지정 가능한 플랫폼 업로드 이미지 URL만 등장 순서대로 추출합니다.
 */
export function extractOwnBodyImageUrls(markdown: string): string[] {
  if (!markdown.trim()) return [];

  const tree = unified().use(remarkParse).use(remarkGfm).parse(markdown);
  const seen = new Set<string>();
  const urls: string[] = [];

  visit(tree, 'image', (node) => {
    const url = node.url.trim();
    if (OWN_MEDIA_IMAGE_PATTERN.test(url) && !seen.has(url)) {
      seen.add(url);
      urls.push(url);
    }
  });

  return urls;
}
