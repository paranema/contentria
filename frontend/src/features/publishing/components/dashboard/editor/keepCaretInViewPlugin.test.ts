import { describe, expect, it } from 'vitest';
import { computeCaretScrollDelta } from './keepCaretInViewPlugin';

describe('computeCaretScrollDelta', () => {
  it('커서가 안전 영역 안에 있으면 스크롤 이동량이 0이다', () => {
    expect(computeCaretScrollDelta({ top: 300, bottom: 324 }, 900)).toBe(0);
  });

  it('커서가 하단 고정 액션 바 안전 영역 아래로 내려가면 아래로 스크롤할 양수를 반환한다', () => {
    // viewportHeight 900, 기본 bottomOffset 112 -> safeBottom 788
    expect(computeCaretScrollDelta({ top: 790, bottom: 814 }, 900)).toBe(26);
  });

  it('커서가 상단 헤더·툴바 안전 영역 위로 올라가면 위로 스크롤할 음수를 반환한다', () => {
    // 기본 topOffset 136
    expect(computeCaretScrollDelta({ top: 100, bottom: 124 }, 900)).toBe(-36);
  });

  it('뷰포트 높이가 상하 안전 여백 합보다 작으면 0을 반환해 불필요한 스크롤 떨림을 막는다', () => {
    expect(computeCaretScrollDelta({ top: 100, bottom: 124 }, 200)).toBe(0);
  });
});
