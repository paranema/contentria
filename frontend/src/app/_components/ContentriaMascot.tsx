interface ContentriaMascotProps {
  className?: string;
}

/**
 * Contentria 팔각형 로고에서 파생된 미니멀 마스코트 SVG입니다.
 * 404 페이지 등 안내 화면에서 친근한 브랜드 인상을 전달하기 위해 사용합니다.
 */
export default function ContentriaMascot({ className = 'h-32 w-36' }: ContentriaMascotProps) {
  return (
    <svg viewBox="0 0 140 130" fill="none" aria-hidden="true" className={className}>
      {/* 바닥 그림자 */}
      <ellipse cx="66" cy="120" rx="34" ry="6" fill="#E0E7FF" />

      {/* 우측 상단 물음표 배지 */}
      <circle cx="114" cy="26" r="12" fill="#EEF2FF" stroke="#C7D2FE" strokeWidth="1.5" />
      <text x="114" y="31" textAnchor="middle" fontSize="14" fontWeight="700" fill="#4F46E5">
        ?
      </text>

      {/* 팔각형 로고 바디 */}
      <g transform="translate(16, 12)">
        <polygon points="30,4 70,4 96,30 96,70 70,96 30,96 4,70 4,30" fill="#4F46E5" />
        <polygon points="30,4 70,4 63,24 37,24" fill="#6366F1" />
        <polygon points="70,4 96,30 76,37 63,24" fill="#4338CA" />
        <polygon points="96,70 70,96 63,76 76,63" fill="#3730A3" />
        <polygon points="4,70 4,30 24,37 24,63" fill="#6366F1" />

        {/* 얼굴 영역 */}
        <rect x="24" y="24" width="52" height="52" rx="14" fill="#FFFFFF" />

        {/* 호기심 어린 눈 */}
        <circle cx="41" cy="48" r="4.5" fill="#1E293B" />
        <circle cx="42.5" cy="46.5" r="1.5" fill="#FFFFFF" />
        <circle cx="60" cy="46" r="5.5" fill="#1E293B" />
        <circle cx="61.8" cy="44.2" r="1.8" fill="#FFFFFF" />

        {/* 한쪽 올라간 눈썹 */}
        <path d="M54 37 Q60 34 65 37" stroke="#4F46E5" strokeWidth="2" strokeLinecap="round" />

        {/* 어리둥절한 입 */}
        <path d="M46 61 Q50 58 54 61" stroke="#64748B" strokeWidth="2" strokeLinecap="round" />

        {/* 은은한 볼 터치 */}
        <ellipse cx="34" cy="56" rx="3.5" ry="2" fill="#E0E7FF" />
        <ellipse cx="66" cy="56" rx="3.5" ry="2" fill="#E0E7FF" />
      </g>

      {/* 돋보기 소품 */}
      <g transform="translate(96, 68) rotate(-18)">
        <circle cx="12" cy="12" r="10" fill="#F8FAFC" stroke="#4F46E5" strokeWidth="3" />
        <path d="M9 8 A5 5 0 0 1 15 8" stroke="#A5B4FC" strokeWidth="2" strokeLinecap="round" />
        <line
          x1="19"
          y1="19"
          x2="27"
          y2="27"
          stroke="#312E81"
          strokeWidth="3.5"
          strokeLinecap="round"
        />
      </g>
    </svg>
  );
}
