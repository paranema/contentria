import { describe, expect, it } from 'vitest';
import { CoffeeChatMessage } from '../types';
import { findLastReadOwnMessageId } from './chatDisplay';

describe('findLastReadOwnMessageId', () => {
  const myId = 'account-me';
  const otherId = 'account-other';

  const makeMessage = (
    messageId: string,
    senderId: string,
    createdAt: string,
    kind: 'TEXT' | 'SYSTEM' = 'TEXT'
  ): CoffeeChatMessage => ({
    messageId,
    sessionId: 'session-1',
    senderId,
    kind,
    body: messageId,
    createdAt,
  });

  it('returns only the latest own TEXT message read by the counterpart', () => {
    const messages = [
      makeMessage('m1', myId, '2026-12-02T07:00:00Z'),
      makeMessage('m2', myId, '2026-12-02T07:01:00Z'),
      makeMessage('m3', otherId, '2026-12-02T07:02:00Z'),
      makeMessage('m4', myId, '2026-12-02T07:03:00Z'),
    ];

    const readAtM2 = new Date('2026-12-02T07:01:30Z').getTime();
    expect(findLastReadOwnMessageId(messages, myId, readAtM2)).toBe('m2');

    const readAll = new Date('2026-12-02T07:05:00Z').getTime();
    expect(findLastReadOwnMessageId(messages, myId, readAll)).toBe('m4');
  });

  it('returns null when counterpart has not read any own messages', () => {
    const messages = [makeMessage('m1', myId, '2026-12-02T07:00:00Z')];
    expect(findLastReadOwnMessageId(messages, myId, null)).toBeNull();
  });
});
