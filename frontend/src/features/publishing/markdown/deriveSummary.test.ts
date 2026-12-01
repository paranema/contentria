import { describe, expect, it } from 'vitest';
import { deriveSummaryFromMarkdown } from './deriveSummary';

describe('deriveSummaryFromMarkdown', () => {
  it('마크다운 문법·이미지·코드 블록·콜아웃 기호를 제외하고 실제 읽히는 문장만 추출한다', () => {
    const markdown = [
      '# 첫 제목',
      '',
      '![배너](https://example.com/a.png)',
      '',
      ':::tip',
      '**핵심** [안내](https://example.com) 문장입니다.',
      ':::',
      '',
      '```ts',
      'const hidden = true;',
      '```',
      '',
      '마지막 `inline` 문장입니다.',
    ].join('\n');

    expect(deriveSummaryFromMarkdown(markdown)).toBe(
      '첫 제목 핵심 안내 문장입니다. 마지막 inline 문장입니다.'
    );
  });

  it('150자를 초과하는 본문은 어절 경계에서 말줄임표로 마무리한다', () => {
    const longBody =
      '도메인별로 API가 깔끔하게 분리된 백엔드와 함께 프론트엔드를 구성하다 보면 화면 하나를 그리기 위해 여러 API의 응답을 합쳐야 하는 순간을 자주 만납니다. ' +
      '예를 들어 홈 화면의 게시글 카드 하나만 보더라도 다음 네 가지 정보가 함께 필요합니다. 출판 API가 내려주는 본문 요약과 미디어 미리보기 정보를 함께 조합합니다.';

    const derived = deriveSummaryFromMarkdown(longBody);
    expect(derived.length).toBeLessThanOrEqual(150);
    expect(derived.endsWith('출판 API가…')).toBe(true);
  });
});
