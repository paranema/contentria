package com.contentria.member.application.required

/** 브라우저가 제출한 사람 확인 토큰을 외부 공급자에 검증 요청하는 아웃바운드 포트이며, 통과 기준 판단은 유스케이스가 담당합니다. */
interface HumanVerifier {
    /** 보이지 않는 확인 [token]의 평가 결과를 반환하며, 공급자가 거부한 토큰이면 `null`을 반환합니다. */
    fun assessInvisible(token: String): InvisibleAssessment?

    /** 체크박스 확인 [token]을 공급자가 승인했는지 여부를 반환합니다. */
    fun acceptsCheckbox(token: String): Boolean
}

/** [score]는 `0.0`(봇)부터 `1.0`(사람) 사이의 점수이며, [action]은 공급자가 반환한 페이지 동작 이름입니다. */
data class InvisibleAssessment(val score: Double, val action: String?)

/** 사람 확인 공급자와 통신할 수 없을 때 발생하는 예외입니다. */
class HumanVerifierUnavailable(cause: Throwable? = null) : RuntimeException("The human check provider could not be reached", cause)
