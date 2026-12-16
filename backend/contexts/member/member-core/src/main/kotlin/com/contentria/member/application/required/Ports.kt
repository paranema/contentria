package com.contentria.member.application.required

import com.contentria.member.domain.account.AuthProvider
import com.contentria.member.domain.account.Role
import java.time.Instant
import java.util.UUID

/** 이메일 주소로 인증 코드를 발송하는 포트이며, 코드 원문은 발송 외의 곳에 노출되지 않습니다. */
interface VerificationCodeSender {
    fun send(email: String, code: String, purpose: CodePurpose)
}

/**
 * 인증 코드의 사용 목적입니다.
 * 메일 본문에 목적을 명시하여 본인이 요청하지 않은 로그인 코드 등을 받은 수신자가 코드를 전달하지 않도록 안내합니다.
 */
enum class CodePurpose {
    SIGN_UP,
    LOGIN,

    /** 이메일 변경 시 소유자 본인 확인을 위해 현재 이메일 주소로 발송하는 코드입니다. */
    EMAIL_CHANGE_CURRENT,

    /** 이메일 변경 시 새 주소의 소유권을 확인하기 위해 새 이메일 주소로 발송하는 코드입니다. */
    EMAIL_CHANGE_NEW,

    WITHDRAWAL,
}

/** [token]을 포함한 비밀번호 설정·재설정 링크를 발송하며, 구체적인 링크 URL 구성은 어댑터가 담당합니다. */
interface PasswordLinkSender {
    fun send(email: String, token: String, purpose: PasswordLinkPurpose)
}

enum class PasswordLinkPurpose {
    /** 소셜 전용 계정이 로그인 상태에서 요청한 최초 비밀번호 설정입니다. */
    SETUP,

    /** 비로그인 상태에서 비밀번호 분실로 요청한 비밀번호 재설정입니다. */
    RESET,
}

/**
 * 계정의 로그인 수단이 추가·제거되거나 이메일이 변경되었을 때 소유자에게 알림을 발송합니다.
 * 트랜잭션 커밋 이후에 발송되므로 발송 실패가 이미 반영된 변경을 되돌리지는 않습니다.
 */
interface AccountNoticeSender {
    fun send(email: String, notice: AccountNotice)
}

sealed interface AccountNotice {
    /** [automatic]은 소셜 로그인 중 이메일 주소 일치로 자동 연동된 경우 `true`입니다. */
    data class SocialProviderLinked(val provider: AuthProvider, val automatic: Boolean) : AccountNotice
    data class SocialProviderUnlinked(val provider: AuthProvider) : AccountNotice

    /** 비밀번호 최초 설정, 변경, 또는 재설정 완료 알림입니다. */
    data object PasswordChanged : AccountNotice

    /** 이메일 주소 변경이 완료된 뒤 이전 이메일 주소로 발송되는 알림입니다. */
    data object EmailChanged : AccountNotice

    /** 신규 소셜 가입이 완료되었을 때 운영자에게 발송되는 알림입니다(DB에 공급자 실명을 저장하지 않습니다). */
    data class SocialSignUpOccurred(
        val provider: AuthProvider,
        val memberEmail: String,
        val displayName: String,
        val providerFullName: String?,
    ) : AccountNotice
}

/** 암호학적으로 안전한 난수원에서 인증 코드를 생성합니다. */
interface VerificationCodeGenerator {
    fun generate(): String
}

/** 별도 저장소 없이 무상태로 액세스 토큰을 서명하고 검증합니다. */
interface AccessTokenCodec {
    fun issue(accountId: UUID, roles: Set<Role>, issuedAt: Instant): IssuedAccessToken
    fun verify(token: String, now: Instant): VerifiedAccessToken?
}

data class IssuedAccessToken(val value: String, val expiresAt: Instant)

data class VerifiedAccessToken(val accountId: UUID, val roles: Set<Role>)
