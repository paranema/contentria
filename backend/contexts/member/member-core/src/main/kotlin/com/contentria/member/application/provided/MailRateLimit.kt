package com.contentria.member.application.provided

/**
 * 인증 코드 및 비밀번호 링크 메일 발송 빈도를 제한하는 유스케이스입니다.
 * 수신자 이메일 기준 재발송 쿨다운·시간당 한도와 요청자 IP 기준 분당·시간당 한도를 함께 검사합니다.
 */
interface CheckMailRateLimitUseCase {
    /** 한도를 초과하면 남은 대기 시간(초)을 담은 [MemberUseCaseException.MailRateLimited]를 던집니다. */
    fun checkAndRecord(action: MailSendAction, recipientEmail: String, clientIp: String? = null)

    /** 5회 오입력으로 기존 시도가 잠겼을 때(`LOCKED`) 사용자가 즉시 새 코드를 받을 수 있도록 쿨다운만 해제합니다. */
    fun clearCooldown(action: MailSendAction, recipientEmail: String)
}

enum class MailSendAction {
    SIGN_UP_CODE,
    LOGIN_CODE,
    PASSWORD_RESET_LINK,
    PASSWORD_SETUP_LINK,
    EMAIL_CHANGE_CODE,
    WITHDRAWAL_CODE,
}
