package com.contentria.member.adapter.provided.web

import com.contentria.member.adapter.provided.web.social.MobileSocialCodeCodec
import com.contentria.member.application.provided.CompleteEmailSignUpCommand
import com.contentria.member.application.provided.CompleteEmailSignUpUseCase
import com.contentria.member.application.provided.IssuedSession
import com.contentria.member.application.provided.LoginWithPasswordUseCase
import com.contentria.member.application.provided.LogoutUseCase
import com.contentria.member.application.provided.RefreshSessionUseCase
import com.contentria.member.application.provided.StartEmailSignUpUseCase
import com.contentria.member.config.MemberProperties
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.mock.web.MockHttpServletRequest
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.Base64
import java.util.UUID

class MobileAuthControllerTest {

    private val accountId = UUID.randomUUID()
    private val attemptId = UUID.randomUUID()
    private val accessExpiresAt = Instant.parse("2026-12-05T12:00:00Z")
    private val refreshExpiresAt = Instant.parse("2026-12-19T12:00:00Z")

    private fun sampleSession(access: String = "access-token", refresh: String = "refresh-token") =
        IssuedSession(accountId, access, accessExpiresAt, refresh, refreshExpiresAt)

    @Test
    @DisplayName("모바일 가입 시작·완료, 로그인, 리프레시, 로그아웃이 쿠키 없이 JSON 토큰 쌍과 상태 코드를 반환한다")
    fun `mobile auth endpoints delegate to use cases without cookies`() {
        var capturedSignUpIp: String? = null
        var capturedSignUpCommand: CompleteEmailSignUpCommand? = null
        var capturedLoginEmail: String? = null
        var capturedRefreshToken: String? = null
        var capturedLogoutToken: String? = null

        val socialCodes = MobileSocialCodeCodec(
            MemberProperties(accessToken = MemberProperties.AccessToken(Base64.getEncoder().encodeToString(ByteArray(32) { 7 }))),
            Clock.fixed(Instant.parse("2026-12-05T11:00:00Z"), ZoneOffset.UTC),
        )

        val controller = MobileAuthController(
            startSignUp = object : StartEmailSignUpUseCase {
                override fun start(email: String, clientIp: String?): UUID {
                    capturedSignUpIp = clientIp
                    return attemptId
                }
            },
            completeSignUp = object : CompleteEmailSignUpUseCase {
                override fun complete(command: CompleteEmailSignUpCommand): IssuedSession {
                    capturedSignUpCommand = command
                    return sampleSession("signup-access", "signup-refresh")
                }
            },
            loginWithPassword = object : LoginWithPasswordUseCase {
                override fun login(email: String, rawPassword: String): IssuedSession {
                    capturedLoginEmail = email
                    return sampleSession("login-access", "login-refresh")
                }
            },
            refreshSession = object : RefreshSessionUseCase {
                override fun refresh(refreshToken: String): IssuedSession {
                    capturedRefreshToken = refreshToken
                    return sampleSession("new-access", "new-refresh")
                }
            },
            logout = object : LogoutUseCase {
                override fun logout(refreshToken: String?) {
                    capturedLogoutToken = refreshToken
                }
            },
            mobileSocialCodes = socialCodes,
        )

        val servletRequest = MockHttpServletRequest().apply { remoteAddr = "198.18.0.10" }
        val startRes = controller.startSignUp(StartSignUpRequest("user@example.com"), servletRequest)
        assertThat(startRes.statusCode).isEqualTo(HttpStatus.ACCEPTED)
        assertThat(startRes.body?.attemptId).isEqualTo(attemptId)
        assertThat(capturedSignUpIp).isEqualTo("198.18.0.10")

        val completeRes = controller.completeSignUp(CompleteSignUpRequest(attemptId, "123456", "password123!"))
        assertThat(completeRes.statusCode).isEqualTo(HttpStatus.CREATED)
        assertThat(completeRes.headers["Set-Cookie"]).isNull()
        assertThat(completeRes.body).isEqualTo(
            MobileSessionResponse(accountId, "signup-access", accessExpiresAt, "signup-refresh", refreshExpiresAt),
        )
        assertThat(capturedSignUpCommand).isEqualTo(CompleteEmailSignUpCommand(attemptId, "123456", "password123!"))

        val loginRes = controller.login(LoginRequest("user@example.com", "password123!"))
        assertThat(loginRes.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(loginRes.headers["Set-Cookie"]).isNull()
        assertThat(loginRes.body?.accessToken).isEqualTo("login-access")
        assertThat(loginRes.body?.refreshToken).isEqualTo("login-refresh")
        assertThat(capturedLoginEmail).isEqualTo("user@example.com")

        val refreshRes = controller.refresh(MobileRefreshRequest("login-refresh"))
        assertThat(refreshRes.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(refreshRes.body?.accessToken).isEqualTo("new-access")
        assertThat(refreshRes.body?.refreshToken).isEqualTo("new-refresh")
        assertThat(capturedRefreshToken).isEqualTo("login-refresh")

        val logoutRes = controller.logout(MobileLogoutRequest("new-refresh"))
        assertThat(logoutRes.statusCode).isEqualTo(HttpStatus.NO_CONTENT)
        assertThat(capturedLogoutToken).isEqualTo("new-refresh")

        val code = socialCodes.issue(sampleSession("social-access", "social-refresh"))
        val exchangeRes = controller.exchangeSocialCode(MobileSocialExchangeRequest(code))
        assertThat(exchangeRes.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(exchangeRes.body?.accessToken).isEqualTo("social-access")
        assertThat(exchangeRes.body?.refreshToken).isEqualTo("social-refresh")
    }
}
