interface RankDeltaBadgeProps {
  rank: number;
  previousRank?: number | null;
  hasPreviousDate?: boolean;
}

/**
 * 직전 수집일 대비 순위 변동(신규 진입, 상승, 하락, 유지)을 간결하게 표시합니다.
 * 비교할 이전 수집일이 없는 첫날에는 배지를 숨겨 불필요한 NEW 도배를 방지합니다.
 */
export default function RankDeltaBadge({
  rank,
  previousRank,
  hasPreviousDate = false,
}: RankDeltaBadgeProps) {
  if (!hasPreviousDate) {
    return null;
  }

  if (previousRank == null) {
    return (
      <span
        aria-label="신규 진입"
        title="어제 순위권에 없던 신규 진입 저장소"
        className="rounded bg-emerald-50 px-1 py-0.5 text-[9px] font-bold leading-none tracking-tight text-emerald-700 ring-1 ring-inset ring-emerald-200/70"
      >
        NEW
      </span>
    );
  }

  const delta = previousRank - rank;

  if (delta > 0) {
    return (
      <span
        aria-label={`전일 대비 ${delta}계단 상승`}
        title={`전일 ${previousRank}위에서 ${delta}계단 상승`}
        className="inline-flex items-center text-[10px] font-bold tabular-nums leading-none text-emerald-600"
      >
        ▲{delta}
      </span>
    );
  }

  if (delta < 0) {
    const drop = Math.abs(delta);
    return (
      <span
        aria-label={`전일 대비 ${drop}계단 하락`}
        title={`전일 ${previousRank}위에서 ${drop}계단 하락`}
        className="inline-flex items-center text-[10px] font-bold tabular-nums leading-none text-rose-500"
      >
        ▼{drop}
      </span>
    );
  }

  return (
    <span
      aria-label="전일과 순위 동일"
      title={`전일과 동일한 ${rank}위`}
      className="text-[10px] font-medium leading-none text-gray-400"
    >
      -
    </span>
  );
}
