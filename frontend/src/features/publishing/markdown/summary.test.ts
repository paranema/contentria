import { describe, expect, it } from 'vitest';
import { formatPostSummary } from './summary';

describe('formatPostSummary', () => {
  it('단일 줄 및 여러 줄 콜아웃 지시자 기호를 걷어 내고 본문만 남긴다', () => {
    expect(formatPostSummary(':::danger ㅇㅇㅇ :::')).toBe('ㅇㅇㅇ');
    expect(formatPostSummary(':::tip[핵심 팁] 중요한 안내입니다. :::')).toBe(
      '핵심 팁 중요한 안내입니다.'
    );
    expect(formatPostSummary('앞 문장 :::note 참고 사항 ::: 뒷 문장')).toBe(
      '앞 문장 참고 사항 뒷 문장'
    );
    expect(formatPostSummary(':::caution :::')).toBe('');
  });

  it('과거 150자 단순 절단으로 음절 중간에서 끊긴 요약문을 어절 경계와 말줄임표로 보정한다', () => {
    const legacy150 =
      '도메인별로 API가 깔끔하게 분리된 백엔드와 함께 프론트엔드를 구성하다 보면 화면 하나를 그리기 위해 여러 API의 응답을 합쳐야 하는 순간을 자주 만납니다. 예를 들어 홈 화면의 게시글 카드 하나만 보더라도 다음 네 가지 정보가 함께 필요합니다. 출판 API가 내려주';

    expect(legacy150).toHaveLength(150);
    expect(formatPostSummary(legacy150)).toMatch(/출판 API가…$/);
  });

  it('이미 말줄임표나 문장 부호로 끝나는 요약문과 짧은 요약문은 그대로 유지한다', () => {
    expect(formatPostSummary('짧은 요약문입니다')).toBe('짧은 요약문입니다');
    expect(formatPostSummary('이미 정리된 요약문입니다…')).toBe('이미 정리된 요약문입니다…');
  });
});
