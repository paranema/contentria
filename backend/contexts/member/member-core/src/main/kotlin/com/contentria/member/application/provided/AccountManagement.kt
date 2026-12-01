package com.contentria.member.application.provided

import java.util.UUID

// 계정 관리 유스케이스를 정의합니다 (docs/contexts/member/01-rules.md, 흐름 4. 계정 관리).
// 계정의 접근 수단을 변경하는 모든 유스케이스는 기존 세션을 모두 종료하고 호출자를 위한 새 세션을 반환합니다 (01-rules.md 공통, 세션 무효화).

interface ChangePasswordUseCase {
    /** 현재 비밀번호를 확인한 뒤 새 비밀번호로 변경합니다. */
    fun change(accountId: UUID, currentPassword: String, newPassword: String): IssuedSession
}

interface RequestPasswordSetupLinkUseCase {
    /** 소셜 전용 계정의 최초 비밀번호 설정을 위해 계정 이메일로 설정 링크를 발송합니다. */
    fun requestSetupLink(accountId: UUID, clientIp: String? = null)
}

interface RequestPasswordResetLinkUseCase {
    /** 비밀번호 분실 시 재설정 링크를 발송하며, [email]을 사용하는 계정의 존재 여부와 무관하게 동일하게 동작합니다. */
    fun requestResetLink(email: String, clientIp: String? = null)
}

interface ResetPasswordWithLinkUseCase {
    /** 비밀번호 설정 또는 재설정 링크의 토큰을 소진하여 새 비밀번호를 반영합니다. */
    fun reset(token: String, newPassword: String): IssuedSession
}

interface StartEmailChangeUseCase {
    /** 현재 주소와 [newEmail]에 각각 인증 코드를 발송하고 시도 ID를 반환합니다. */
    fun start(accountId: UUID, newEmail: String, clientIp: String? = null): UUID
}

interface CompleteEmailChangeUseCase {
    fun complete(accountId: UUID, attemptId: UUID, currentAddressCode: String, newAddressCode: String): IssuedSession
}

interface StartWithdrawalUseCase {
    /** 계정의 이메일 주소로 탈퇴 확인 코드를 발송하고 시도 ID를 반환합니다. */
    fun start(accountId: UUID, clientIp: String? = null): UUID
}

interface CompleteWithdrawalUseCase {
    /** 계정을 종료하고 프로필에 탈퇴 표시를 남기며, 호출자 세션을 포함한 모든 세션을 종료합니다. */
    fun complete(accountId: UUID, attemptId: UUID, code: String)
}
