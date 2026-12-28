package com.contentria.member.adapter.provided.web

import com.contentria.member.application.provided.IssuedSession
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

/** 사람 확인 토큰의 최대 길이입니다. Google 토큰은 약 2KB입니다. */
private const val HUMAN_TOKEN_MAX = 4096

data class StartSignUpRequest(
    @field:NotBlank @field:Size(max = 255) val email: String,
    @field:Size(max = HUMAN_TOKEN_MAX) val recaptchaV3Token: String? = null,
    @field:Size(max = HUMAN_TOKEN_MAX) val recaptchaV2Token: String? = null,
)

/** 인증 코드를 발송하는 모든 요청의 응답으로, 코드 제출 시 함께 전달해야 하는 시도 ID를 담습니다. */
data class CodeSentResponse(val attemptId: UUID)

data class CompleteSignUpRequest(
    @field:NotNull val attemptId: UUID,
    @field:Pattern(regexp = "\\d{6}") val code: String,
    // BCrypt는 최대 72바이트까지만 처리하므로 초과 입력이 조용히 잘리지 않도록 길이를 제한합니다.
    @field:Size(min = 8, max = 72) val password: String,
)

data class LoginRequest(
    @field:NotBlank @field:Size(max = 255) val email: String,
    @field:NotBlank @field:Size(max = 72) val password: String,
    @field:Size(max = HUMAN_TOKEN_MAX) val recaptchaV3Token: String? = null,
    @field:Size(max = HUMAN_TOKEN_MAX) val recaptchaV2Token: String? = null,
)

data class StartCodeLoginRequest(
    @field:NotBlank @field:Size(max = 255) val email: String,
    @field:Size(max = HUMAN_TOKEN_MAX) val recaptchaV3Token: String? = null,
    @field:Size(max = HUMAN_TOKEN_MAX) val recaptchaV2Token: String? = null,
)

data class CompleteCodeLoginRequest(
    @field:NotNull val attemptId: UUID,
    @field:Pattern(regexp = "\\d{6}") val code: String,
)

data class ChangePasswordRequest(
    @field:NotBlank @field:Size(max = 72) val currentPassword: String,
    @field:Size(min = 8, max = 72) val newPassword: String,
)

data class PasswordResetLinkRequest(
    @field:NotBlank @field:Size(max = 255) val email: String,
    @field:Size(max = HUMAN_TOKEN_MAX) val recaptchaV3Token: String? = null,
    @field:Size(max = HUMAN_TOKEN_MAX) val recaptchaV2Token: String? = null,
)

data class ResetPasswordRequest(
    @field:NotBlank @field:Size(max = 100) val token: String,
    @field:Size(min = 8, max = 72) val newPassword: String,
)

data class StartEmailChangeRequest(
    @field:NotBlank @field:Size(max = 255) val newEmail: String,
)

data class CompleteEmailChangeRequest(
    @field:NotNull val attemptId: UUID,
    @field:Pattern(regexp = "\\d{6}") val currentAddressCode: String,
    @field:Pattern(regexp = "\\d{6}") val newAddressCode: String,
)

data class CompleteWithdrawalRequest(
    @field:NotNull val attemptId: UUID,
    @field:Pattern(regexp = "\\d{6}") val code: String,
)

data class RenameProfileRequest(
    @field:NotBlank val displayName: String,
)

data class ChangeProfilePictureRequest(
    @field:Size(max = 2048) val pictureUrl: String? = null,
)

/** 토큰 원문은 쿠키로만 전달하며, 응답 본문에는 로그인한 계정 ID와 액세스 토큰 만료 시각만 담습니다. */
data class SessionResponse(val accountId: UUID, val accessTokenExpiresAt: Instant)

data class MobileRefreshRequest(
    @field:NotBlank val refreshToken: String,
)

data class MobileLogoutRequest(
    val refreshToken: String? = null,
)

data class MobileSocialExchangeRequest(
    @field:NotBlank val code: String,
)

/** 네이티브 모바일 클라이언트에 액세스·리프레시 토큰 쌍을 JSON으로 전달하는 응답입니다. */
data class MobileSessionResponse(
    val accountId: UUID,
    val accessToken: String,
    val accessTokenExpiresAt: Instant,
    val refreshToken: String,
    val refreshTokenExpiresAt: Instant,
) {
    companion object {
        fun from(session: IssuedSession): MobileSessionResponse = MobileSessionResponse(
            accountId = session.accountId,
            accessToken = session.accessToken,
            accessTokenExpiresAt = session.accessTokenExpiresAt,
            refreshToken = session.refreshToken,
            refreshTokenExpiresAt = session.refreshTokenExpiresAt,
        )
    }
}

data class MyCredentialsResponse(val providers: List<String>)

data class ErrorResponse(
    val code: String,
    val message: String,
    val providers: Set<String>? = null,
    val retryAfterSeconds: Long? = null,
)
