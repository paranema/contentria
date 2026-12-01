export const POST_SUMMARY_MAX_LENGTH = 300;
export const POST_SUMMARY_DERIVED_LENGTH = 150;
const WORD_BOUNDARY_LOOKBACK = 20;

const ADMONITION_OPEN_PATTERN =
  /:{3,}\s*(?:note|tip|info|caution|warning|danger)\b(?:\[([^\]]*)\])?(?:\{[^}]*\})?/gi;
const ADMONITION_CLOSE_PATTERN = /(?:^|\s):{3,}(?=\s|$)/g;
const TERMINAL_PUNCTUATION_PATTERN = /[.!?…)\]”’"']$/;
const TRAILING_PUNCTUATION_PATTERN = /[,;:·\s]+$/;

/** 본문 평문이 최대 길이를 넘을 때 백엔드 `PostSummaries`와 동일하게 어절 경계에서 말줄임표로 자릅니다. */
export function truncateSummaryCleanly(
  plainText: string,
  maxLength: number = POST_SUMMARY_DERIVED_LENGTH
): string {
  const normalized = plainText.replace(/\s+/g, ' ').trim();
  if (normalized.length <= maxLength) return normalized;

  const headLimit = maxLength - 1;
  const head = normalized.slice(0, headLimit);
  const cutAtWordBoundary = /\s/.test(normalized[headLimit] ?? '')
    ? head
    : (() => {
        const lastSpace = head.lastIndexOf(' ');
        return lastSpace >= headLimit - WORD_BOUNDARY_LOOKBACK && lastSpace > 0
          ? head.slice(0, lastSpace)
          : head;
      })();

  const cleaned = cutAtWordBoundary.replace(TRAILING_PUNCTUATION_PATTERN, '');
  return cleaned ? `${cleaned}…` : `${head.trimEnd()}…`;
}

/**
 * 목록 화면에 노출할 게시글 요약문을 정제합니다.
 * 기존 DB에 이미 저장된 요약문에 남아 있을 수 있는 콜아웃 지시자(`:::danger ... :::`)를 제거하고,
 * 과거 150자 단순 절단으로 어절 중간에서 끊긴 요약문은 어절 경계와 말줄임표로 매끄럽게 다듬습니다.
 */
export function formatPostSummary(summary: string): string {
  if (!summary) return '';

  const trimmedOriginal = summary.trim();
  const hadDirective = trimmedOriginal.includes(':::');

  const withoutDirectives = trimmedOriginal
    .replace(ADMONITION_OPEN_PATTERN, (_, label: string | undefined) => {
      const cleanLabel = label?.trim();
      return cleanLabel ? ` ${cleanLabel} ` : ' ';
    })
    .replace(ADMONITION_CLOSE_PATTERN, ' ')
    .replace(/\s+/g, ' ')
    .trim();

  if (!withoutDirectives) return '';

  // 과거 백엔드에서 150자로 단순 절단되어 마침표·말줄임표 없이 끝난 요약문을 어절 단위로 보정합니다.
  if (
    !hadDirective &&
    trimmedOriginal.length === POST_SUMMARY_DERIVED_LENGTH &&
    !TERMINAL_PUNCTUATION_PATTERN.test(withoutDirectives)
  ) {
    const lastSpace = withoutDirectives.lastIndexOf(' ');
    const base =
      lastSpace >= withoutDirectives.length - WORD_BOUNDARY_LOOKBACK && lastSpace > 0
        ? withoutDirectives.slice(0, lastSpace)
        : withoutDirectives.slice(0, POST_SUMMARY_DERIVED_LENGTH - 1);
    const cleanedBase = base.replace(TRAILING_PUNCTUATION_PATTERN, '');
    return cleanedBase
      ? `${cleanedBase}…`
      : `${withoutDirectives.slice(0, POST_SUMMARY_DERIVED_LENGTH - 1)}…`;
  }

  return withoutDirectives;
}
