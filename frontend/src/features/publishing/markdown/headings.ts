import GithubSlugger from 'github-slugger';
import { toString } from 'mdast-util-to-string';
import remarkParse from 'remark-parse';
import { unified } from 'unified';
import { visit } from 'unist-util-visit';

/** 목차(TOC) 구성을 위해 본문에서 추출한 헤딩 항목입니다. */
export interface Heading {
  id: string;
  text: string;
  level: number;
}

/**
 * 마크다운 본문에서 1~3단계 헤딩을 추출하고 rehype-slug와 동일한 GitHub 슬러그 규칙으로 ID를 생성합니다.
 * 4단계 이하 헤딩이 동일한 문구를 갖더라도 슬러그 일련번호가 어긋나지 않도록 모든 헤딩에서 슬러거를 호출합니다.
 */
export function headingsOf(markdown: string): Heading[] {
  const headings: Heading[] = [];
  const slugger = new GithubSlugger();
  visit(unified().use(remarkParse).parse(markdown), 'heading', (node) => {
    const text = toString(node);
    const id = slugger.slug(text);
    if (node.depth <= 3 && text.trim().length > 0) {
      headings.push({ id, text, level: node.depth });
    }
  });
  return headings;
}

/** 마크다운 본문의 순수 글자 수를 기준으로 예상 읽기 시간(분, 최소 1분)을 계산합니다. */
export function estimateReadingMinutes(markdown: string): number {
  const plain = toString(unified().use(remarkParse).parse(markdown)).replace(/\s+/g, '');
  return Math.max(1, Math.ceil(plain.length / 450));
}
