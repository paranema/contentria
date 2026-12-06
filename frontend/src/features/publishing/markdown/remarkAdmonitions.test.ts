import { describe, expect, it } from 'vitest';
import { toString } from 'mdast-util-to-string';
import type { Root } from 'mdast';
import remarkDirective from 'remark-directive';
import remarkGfm from 'remark-gfm';
import remarkParse from 'remark-parse';
import { unified } from 'unified';
import { visit } from 'unist-util-visit';
import { remarkAdmonitions } from './remarkAdmonitions';

function runPipeline(markdown: string): Root {
  const processor = unified()
    .use(remarkParse)
    .use(remarkGfm)
    .use(remarkDirective)
    .use(remarkAdmonitions);
  return processor.runSync(processor.parse(markdown), markdown) as Root;
}

describe('remarkAdmonitions', () => {
  it('일반 본문의 1:1이나 시각(14:30) 등 콜론 표현을 textDirective로 깨뜨리지 않고 원문 그대로 보존한다', () => {
    const markdown =
      '- **커피챗(`coffeechat`)**: 블로그별 1:1 신청·수락 관리 및 14:30 SSE 기반 실시간 대화';
    const tree = runPipeline(markdown);

    let directiveCount = 0;
    visit(tree, (node) => {
      if (node.type === 'textDirective' || node.type === 'leafDirective') {
        directiveCount += 1;
      }
    });

    expect(directiveCount).toBe(0);
    expect(toString(tree)).toBe(
      '커피챗(coffeechat): 블로그별 1:1 신청·수락 관리 및 14:30 SSE 기반 실시간 대화'
    );
  });

  it('인라인 :note나 :tip 같은 표현은 알림 상자로 변환하지 않고 일반 텍스트로 유지한다', () => {
    const markdown = '예시 표현 key:note 와 pro:tip 은 그대로 보여야 합니다.';
    const tree = runPipeline(markdown);

    expect(toString(tree)).toBe('예시 표현 key:note 와 pro:tip 은 그대로 보여야 합니다.');
  });

  it('지원되는 containerDirective 알림 상자는 admonition 메타데이터를 부여하고 내부 1:1 텍스트도 보존한다', () => {
    const markdown = [':::tip', '블로그별 1:1 커피챗을 지원합니다.', ':::'].join('\n');
    const tree = runPipeline(markdown);

    const admonitions: Array<{ hName?: unknown; className?: unknown }> = [];
    visit(tree, (node) => {
      if (node.type !== 'containerDirective') return;
      const data = node.data as { hName?: unknown; hProperties?: { className?: unknown } };
      admonitions.push({
        hName: data?.hName,
        className: data?.hProperties?.className,
      });
    });

    expect(admonitions).toEqual([{ hName: 'div', className: 'admonition admonition-tip' }]);
    expect(toString(tree)).toBe('블로그별 1:1 커피챗을 지원합니다.');
  });

  it('지원하지 않는 leafDirective와 containerDirective도 본문 내용을 잃지 않고 복원한다', () => {
    const markdown = ['::unknown', '', ':::custom', '본문 1:1 내용', ':::'].join('\n');
    const tree = runPipeline(markdown);

    expect(toString(tree)).toContain('::unknown');
    expect(toString(tree)).toContain('본문 1:1 내용');
  });
});
