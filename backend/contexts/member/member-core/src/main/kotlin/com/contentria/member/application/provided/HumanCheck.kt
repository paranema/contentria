package com.contentria.member.application.provided

/**
 * 자동화 스크립트의 대량 메일 발송이나 비밀번호 무차별 대입을 막기 위해
 * 메일 발송 또는 비밀번호 검증 전에 수행하는 사람 확인 유스케이스입니다 (`docs/contexts/member/01-rules.md`, 사람 확인).
 */
interface CheckHumanUseCase {
    /**
     * 검증을 통과하지 못하면 [MemberUseCaseException.HumanCheckRequired](체크박스 표시 후 재시도 필요),
     * [MemberUseCaseException.HumanCheckFailed], 또는 [MemberUseCaseException.HumanCheckUnavailable]을 던집니다.
     */
    fun check(proof: HumanProof, action: HumanAction)
}

/** 브라우저가 전달하는 사람 확인 증명으로, 보이지 않는 확인(v3) 토큰과 추가 요청 시 제출되는 체크박스(v2) 토큰을 담습니다. */
data class HumanProof(val v3Token: String?, val v2Token: String?)

/** 보이지 않는 확인이 실행된 작업 구분이며, 다른 작업에서 발급된 토큰은 인정되지 않습니다. */
enum class HumanAction(val value: String) {
    SIGN_UP("sign_up"),
    LOGIN("login"),
    LOGIN_CODE("login_code"),
    PASSWORD_RESET("password_reset"),
}
