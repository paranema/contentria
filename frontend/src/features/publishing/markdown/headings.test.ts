import { describe, expect, it } from 'vitest';
import { estimateReadingMinutes, headingsOf } from './headings';

describe('headingsOf', () => {
  it('extracts depth 1 to 3 headings and keeps slugger counters aligned with deeper headings', () => {
    const markdown = ['## 시작하며', '### 문제 원인', '#### 문제 원인', '### 문제 원인'].join(
      '\n\n'
    );

    expect(headingsOf(markdown)).toEqual([
      { id: '시작하며', text: '시작하며', level: 2 },
      { id: '문제-원인', text: '문제 원인', level: 3 },
      { id: '문제-원인-2', text: '문제 원인', level: 3 },
    ]);
  });
});

describe('estimateReadingMinutes', () => {
  it('returns at least 1 minute for short posts', () => {
    expect(estimateReadingMinutes('짧은 본문입니다.')).toBe(1);
  });
});
