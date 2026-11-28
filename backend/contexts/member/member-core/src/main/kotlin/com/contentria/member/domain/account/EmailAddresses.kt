package com.contentria.member.domain.account

/**
 * 계정, 가입 시도, 자동 연동 등 이메일 주소를 저장하거나 비교하는 모든 곳에서 공유하는 단일 이메일 정규화 규칙입니다
 * (`docs/contexts/member/01-rules.md`, 공통: 이메일 정규화).
 */
object EmailAddresses {

    const val MAX_LENGTH = 255

    /**
     * 실제 사용 가능한 주소를 잘못 거부하지 않도록 최소한의 형식만 검사하며,
     * 실제 수신 가능 여부는 인증 메일 도달로 확인합니다.
     */
    private val PATTERN = Regex("""^[^\s@]+@[^\s@]+\.[^\s@]+$""")

    /**
     * `A@x.com`과 `a@x.com`이 중복 가입되지 않도록 앞뒤 공백 제거와 소문자 변환 후 형식을 검증합니다.
     * 점(`.`)과 `+` 별칭은 그대로 유지하며, 정규화된 단일 형태로 저장해야 DB 유일성 제약조건이 온전히 동작합니다.
     */
    fun normalize(raw: String): String {
        val normalized = raw.trim().lowercase()
        if (normalized.length > MAX_LENGTH || !PATTERN.matches(normalized)) {
            throw AccountException.InvalidEmail(raw)
        }
        return normalized
    }
}
