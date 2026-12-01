package com.contentria.app.api

import com.contentria.member.application.required.CodePurpose
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.server.LocalServerPort
import java.util.UUID

/**
 * 인증 코드 및 비밀번호 재설정 링크 발송 API의 속도 제한(429, Retry-After),
 * 미가입 이메일 계정 은닉 일관성, 5회 오입력 잠금 후 즉시 재발송 허용, IP 버스트 차단을 검증합니다.
 */
class MailRateLimitIntegrationTest : ApiIntegrationTest() {

    @LocalServerPort
    private var port: Int = 0

    @Autowired
    private lateinit var codes: RecordingCodeSender

    @Test
    @DisplayName("코드 로그인과 비밀번호 재설정은 가입·미가입 이메일 모두 60초 내 재요청 시 동일하게 429와 Retry-After를 반환한다")
    fun `cooldown applies identically to registered and unregistered emails`() {
        val registered = "ratelimit-reg-${UUID.randomUUID()}@contentria.com"
        TestBrowser(port).signUpAsNewMember(codes, registered)
        val unregistered = "ratelimit-unreg-${UUID.randomUUID()}@contentria.com"

        // 1. 코드 로그인: 가입 이메일과 미가입 이메일 모두 두 번째 연속 요청이 429로 차단됨
        assertThat(
            TestBrowser(port).post(
                "/auth/login/code/start",
                """{"email":"$registered","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""",
            ).statusCode(),
        ).isEqualTo(202)

        val regBlocked = TestBrowser(port).post(
            "/auth/login/code/start",
            """{"email":"$registered","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""",
        )
        assertThat(regBlocked.statusCode()).isEqualTo(429)
        assertThat(regBlocked.headers().firstValue("Retry-After")).isPresent
        assertThat(regBlocked.field("code")).isEqualTo("TOO_MANY_REQUESTS")
        assertThat(regBlocked.body()).contains("\"retryAfterSeconds\":")

        assertThat(
            TestBrowser(port).post(
                "/auth/login/code/start",
                """{"email":"$unregistered","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""",
            ).statusCode(),
        ).isEqualTo(202)

        val unregBlocked = TestBrowser(port).post(
            "/auth/login/code/start",
            """{"email":"$unregistered","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""",
        )
        assertThat(unregBlocked.statusCode()).isEqualTo(429)
        assertThat(unregBlocked.field("code")).isEqualTo("TOO_MANY_REQUESTS")

        // 2. 비밀번호 재설정 링크: 미가입 이메일도 동일하게 연속 호출 시 429 반환
        val unknownReset = "ratelimit-reset-${UUID.randomUUID()}@contentria.com"
        assertThat(
            TestBrowser(port).post(
                "/auth/password/reset-link",
                """{"email":"$unknownReset","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""",
            ).statusCode(),
        ).isEqualTo(202)
        assertThat(
            TestBrowser(port).post(
                "/auth/password/reset-link",
                """{"email":"$unknownReset","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""",
            ).statusCode(),
        ).isEqualTo(429)
    }

    @Test
    @DisplayName("5회 코드 오입력으로 시도가 잠기면(VERIFICATION_LOCKED) 60초를 기다리지 않고도 즉시 새 코드를 받을 수 있다")
    fun `unlocks cooldown immediately when attempt becomes locked`() {
        val email = "ratelimit-lock-${UUID.randomUUID()}@contentria.com"
        val browser = TestBrowser(port)
        browser.signUpAsNewMember(codes, email)

        val loginBrowser = TestBrowser(port)
        val first = loginBrowser.post(
            "/auth/login/code/start",
            """{"email":"$email","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""",
        )
        assertThat(first.statusCode()).isEqualTo(202)
        val attemptId = first.field("attemptId")
        val realCode = codes.lastCodeFor(email, CodePurpose.LOGIN)
        val wrongCode = if (realCode == "000000") "999999" else "000000"

        repeat(4) {
            assertThat(
                TestBrowser(port).post(
                    "/auth/login/code/complete",
                    """{"attemptId":"$attemptId","code":"$wrongCode"}""",
                ).field("code"),
            ).isEqualTo("VERIFICATION_MISMATCH")
        }
        val fifth = TestBrowser(port).post(
            "/auth/login/code/complete",
            """{"attemptId":"$attemptId","code":"$wrongCode"}""",
        )
        assertThat(fifth.field("code")).isEqualTo("VERIFICATION_LOCKED")

        // 잠긴 직후에는 60초 전이라도 새 코드 발급이 허용됩니다.
        val reissued = TestBrowser(port).post(
            "/auth/login/code/start",
            """{"email":"$email","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""",
        )
        assertThat(reissued.statusCode()).isEqualTo(202)
    }

    @Test
    @DisplayName("동일 클라이언트 IP에서 이메일 주소를 바꿔 가며 1분에 5회를 초과해 요청하면 6번째부터 429로 차단된다")
    fun `blocks ip burst across distinct recipient emails`() {
        val sameIpBrowser = TestBrowser(port)
        repeat(5) { idx ->
            val target = "burst-$idx-${UUID.randomUUID()}@contentria.com"
            assertThat(
                sameIpBrowser.post(
                    "/auth/sign-up/start",
                    """{"email":"$target","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""",
                ).statusCode(),
            ).isEqualTo(202)
        }

        val sixth = sameIpBrowser.post(
            "/auth/sign-up/start",
            """{"email":"burst-6-${UUID.randomUUID()}@contentria.com","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""",
        )
        assertThat(sixth.statusCode()).isEqualTo(429)
        assertThat(sixth.field("code")).isEqualTo("TOO_MANY_REQUESTS")
    }
}
