import { CoffeeChatMessage, CoffeeChatStatus } from '../types';

export function statusBadgeMeta(status: CoffeeChatStatus): { label: string; className: string } {
  switch (status) {
    case 'PENDING':
      return {
        label: '신청 대기',
        className: 'border-amber-200 bg-amber-50 text-amber-700',
      };
    case 'ACTIVE':
      return {
        label: '대화 중',
        className: 'border-emerald-200 bg-emerald-50 text-emerald-700',
      };
    case 'COMPLETED':
      return {
        label: '상담 완료',
        className: 'border-slate-200 bg-slate-100 text-slate-600',
      };
    case 'DECLINED':
      return {
        label: '거절됨',
        className: 'border-rose-200 bg-rose-50 text-rose-700',
      };
    case 'CANCELED':
      return {
        label: '신청 취소',
        className: 'border-gray-200 bg-gray-100 text-gray-500',
      };
    case 'EXPIRED':
      return {
        label: '기간 만료',
        className: 'border-gray-200 bg-gray-100 text-gray-500',
      };
  }
}

export function formatMessageTime(iso: string): string {
  return new Intl.DateTimeFormat('ko-KR', {
    hour: 'numeric',
    minute: '2-digit',
  }).format(new Date(iso));
}

/**
 * 내가 보낸 텍스트 메시지 중 상대방이 확인한 가장 마지막 메시지 ID 하나만 반환합니다.
 * 말풍선마다 '읽음'을 반복하지 않고 마지막 확인 지점에만 깔끔하게 1회 표시합니다.
 */
export function findLastReadOwnMessageId(
  messages: CoffeeChatMessage[],
  currentAccountId: string | undefined,
  counterpartLastReadMs: number | null
): string | null {
  if (!currentAccountId || counterpartLastReadMs === null) return null;
  for (let i = messages.length - 1; i >= 0; i -= 1) {
    const msg = messages[i];
    if (
      msg.kind === 'TEXT' &&
      msg.senderId === currentAccountId &&
      counterpartLastReadMs >= new Date(msg.createdAt).getTime()
    ) {
      return msg.messageId;
    }
  }
  return null;
}
