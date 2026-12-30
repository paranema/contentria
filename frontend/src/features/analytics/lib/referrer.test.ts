import { beforeEach, describe, expect, it } from 'vitest';
import { consumeVisitReferrer, resetVisitReferrerState } from './referrer';

describe('consumeVisitReferrer', () => {
  beforeEach(() => {
    resetVisitReferrerState();
  });

  it('첫 방문에서는 외부 document.referrer를 그대로 반환하고 이후 내부 이동에서는 현재 origin을 반환한다', () => {
    expect(consumeVisitReferrer('https://www.google.com/', 'https://www.contentria.com')).toBe(
      'https://www.google.com/'
    );
    expect(consumeVisitReferrer('https://www.google.com/', 'https://www.contentria.com')).toBe(
      'https://www.contentria.com'
    );
  });

  it('직접 유입(빈 referrer)으로 들어온 첫 방문은 null을 반환하고 다음 이동부터 내부 origin을 반환한다', () => {
    expect(consumeVisitReferrer('', 'https://www.contentria.com')).toBeNull();
    expect(consumeVisitReferrer('', 'https://www.contentria.com')).toBe(
      'https://www.contentria.com'
    );
  });
});
