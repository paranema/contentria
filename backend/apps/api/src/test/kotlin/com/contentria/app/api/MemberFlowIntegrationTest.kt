package com.contentria.app.api

import com.contentria.member.application.provided.CheckMailRateLimitUseCase
import com.contentria.member.application.provided.MailSendAction
import com.contentria.member.application.required.CodePurpose
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.server.LocalServerPort
import java.util.UUID

/**
 * 실제 PostgreSQL과 브라우저 쿠키 동작을 통해 회원 가입·로그인·세션 관리 흐름을 검증합니다.
 */
class MemberFlowIntegrationTest : ApiIntegrationTest() {

    @LocalServerPort
    private var port: Int = 0

    @Autowired
    private lateinit var codes: RecordingCodeSender

    @Autowired
    private lateinit var mailRateLimits: CheckMailRateLimitUseCase

    @Test
    @DisplayName("이메일 가입, 프로필, 로그인, 토큰 교체가 끝까지 동작한다")
    fun `sign-up, profile, login and refresh`() {
        val browser = TestBrowser(port)
        val email = "reader-${UUID.randomUUID()}@contentria.com"
        val password = "correct horse battery"

        // 가입을 시작해도 인증 완료 전까지 계정은 생성되지 않습니다.
        val started = browser.post("/auth/sign-up/start", """{"email":"${email.uppercase()}","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""")
        assertThat(started.statusCode()).isEqualTo(202)
        val attemptId = started.field("attemptId")
        val code = codes.lastCodeFor(email)

        // 잘못된 코드는 거부하고 실패 횟수를 기록합니다.
        val wrong = browser.post("/auth/sign-up/complete", completion(attemptId, wrongCodeFor(code), password))
        assertThat(wrong.statusCode()).isEqualTo(400)
        assertThat(wrong.body()).contains("VERIFICATION_MISMATCH")

        // 올바른 코드를 제출하면 계정, 프로필, 세션 쿠키가 생성됩니다.
        val completed = browser.post("/auth/sign-up/complete", completion(attemptId, code, password))
        assertThat(completed.statusCode()).isEqualTo(201)
        assertThat(browser.cookie("accessToken")).isNotNull()
        assertThat(browser.cookie("refreshToken")).isNotNull()

        // 완료된 가입 시도는 재사용할 수 없습니다.
        val reused = browser.post("/auth/sign-up/complete", completion(attemptId, code, password))
        assertThat(reused.statusCode()).isEqualTo(400)

        // 내 프로필 조회 시 자동 생성된 표시 이름과 정규화된 이메일을 반환합니다.
        val profile = browser.get("/me/profile")
        assertThat(profile.statusCode()).isEqualTo(200)
        assertThat(profile.field("email")).isEqualTo(email)
        assertThat(profile.field("displayName")).matches(".+_.+_\\d{4}")

        val renamed = browser.patch("/me/profile", """{"displayName":"  새 이름 ${UUID.randomUUID().toString().take(8)}  "}""")
        assertThat(renamed.statusCode()).isEqualTo(200)
        assertThat(renamed.field("displayName")).startsWith("새 이름 ")

        // 이미 가입된 이메일로 재가입을 시도하면 409와 등록된 인증 수단을 반환합니다.
        val duplicate = browser.post("/auth/sign-up/start", """{"email":"$email","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""")
        assertThat(duplicate.statusCode()).isEqualTo(409)
        assertThat(duplicate.body()).contains("EMAIL_ALREADY_REGISTERED", "EMAIL")

        // 잘못된 비밀번호와 미등록 이메일에 대해 동일한 401 응답을 반환합니다.
        val other = TestBrowser(port)
        assertThat(other.post("/auth/login", login(email, "wrong password")).statusCode()).isEqualTo(401)
        assertThat(other.post("/auth/login", login("nobody-${UUID.randomUUID()}@contentria.com", password)).statusCode()).isEqualTo(401)
        assertThat(other.post("/auth/login", login(email, password)).statusCode()).isEqualTo(200)
        assertThat(other.get("/me/profile").statusCode()).isEqualTo(200)

        // 토큰 갱신 시 새 리프레시 토큰이 발급되며, 유예 구간 내 이전 토큰 재요청에는 동일한 새 토큰을 반환합니다.
        val oldRefresh = other.cookie("refreshToken")!!
        assertThat(other.post("/auth/refresh", "").statusCode()).isEqualTo(200)
        val rotatedRefresh = other.cookie("refreshToken")!!
        assertThat(rotatedRefresh).isNotEqualTo(oldRefresh)
        val concurrent = TestBrowser(port)
        assertThat(concurrent.postWithCookie("/auth/refresh", "refreshToken=$oldRefresh").statusCode()).isEqualTo(200)
        assertThat(concurrent.cookie("refreshToken")).isEqualTo(rotatedRefresh)

        // 인증 토큰 없이는 내 프로필을 조회할 수 없습니다.
        assertThat(TestBrowser(port).get("/me/profile").statusCode()).isEqualTo(401)
    }

    /**
     * 코드 오입력 요청이 각각 별도 트랜잭션으로 커밋되어야 실패 횟수가 누적됩니다.
     * 예외로 인해 롤백되면 잠금이 걸리지 않으므로 실제 HTTP 요청 단위로 잠금 여부를 검증합니다.
     */
    @Test
    @DisplayName("틀린 코드가 5번 쌓이면 맞는 코드를 내도 잠겨 있다. 실패 횟수가 요청마다 저장된다")
    fun `five wrong codes lock the attempt across requests`() {
        val browser = TestBrowser(port)
        val email = "locked-${UUID.randomUUID()}@contentria.com"
        val attemptId = browser.post("/auth/sign-up/start", """{"email":"$email","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""").field("attemptId")
        val code = codes.lastCodeFor(email)

        val failures = (1..MAX_FAILED_ATTEMPTS).map {
            browser.post("/auth/sign-up/complete", completion(attemptId, wrongCodeFor(code), "correct horse battery"))
        }
        assertThat(failures.dropLast(1)).allSatisfy { assertThat(it.body()).contains("VERIFICATION_MISMATCH") }
        assertThat(failures.last().body()).contains("VERIFICATION_LOCKED")

        val withRightCode = browser.post("/auth/sign-up/complete", completion(attemptId, code, "correct horse battery"))
        assertThat(withRightCode.statusCode()).isEqualTo(400)
        assertThat(withRightCode.body()).contains("VERIFICATION_LOCKED")
        assertThat(browser.cookie("accessToken")).isNull()
    }

    @Test
    @DisplayName("이메일 코드로 로그인한다. 다시 요청하면 이전 코드는 무효다")
    fun `code login`() {
        val email = signUp()
        val browser = TestBrowser(port)

        // 코드를 재발송(쿨다운 경과 후)하면 이전 인증 시도는 만료 처리됩니다.
        val first = browser.post("/auth/login/code/start", """{"email":"$email","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""")
        assertThat(first.statusCode()).isEqualTo(202)
        val firstCode = codes.lastCodeFor(email, CodePurpose.LOGIN)
        mailRateLimits.clearCooldown(MailSendAction.LOGIN_CODE, email)
        val attemptId = browser.post("/auth/login/code/start", """{"email":"${email.uppercase()}","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""").field("attemptId")
        val code = codes.lastCodeFor(email, CodePurpose.LOGIN)
        val stale = browser.post("/auth/login/code/complete", codeLogin(first.field("attemptId"), firstCode))
        assertThat(stale.body()).contains("VERIFICATION_EXPIRED")

        val wrong = browser.post("/auth/login/code/complete", codeLogin(attemptId, wrongCodeFor(code)))
        assertThat(wrong.statusCode()).isEqualTo(400)
        assertThat(wrong.body()).contains("VERIFICATION_MISMATCH")

        val completed = browser.post("/auth/login/code/complete", codeLogin(attemptId, code))
        assertThat(completed.statusCode()).isEqualTo(200)
        assertThat(browser.cookie("accessToken")).isNotNull()
        assertThat(browser.get("/me/profile").field("email")).isEqualTo(email)

        // 이미 사용한 인증 시도는 재사용할 수 없습니다.
        assertThat(TestBrowser(port).post("/auth/login/code/complete", codeLogin(attemptId, code)).body()).contains("VERIFICATION_EXPIRED")
    }

    @Test
    @DisplayName("없는 주소로 코드 로그인을 요청하면 코드를 보내지 않고, 있는 주소와 같은 모양으로 답한다")
    fun `code login does not reveal whether an address is registered`() {
        val registered = signUp()
        val unknown = "nobody-${UUID.randomUUID()}@contentria.com"

        val forRegistered = TestBrowser(port).post("/auth/login/code/start", """{"email":"$registered","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""")
        val forUnknown = TestBrowser(port).post("/auth/login/code/start", """{"email":"$unknown","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""")

        assertThat(forUnknown.statusCode()).isEqualTo(forRegistered.statusCode())
        assertThat(forUnknown.body().replace(UUID_PATTERN, "<id>")).isEqualTo(forRegistered.body().replace(UUID_PATTERN, "<id>"))
        assertThat(codes.sentAnyTo(unknown)).isFalse()

        // 미등록 주소로 발급된 시도 ID에 코드를 제출하면 만료된 시도와 동일한 오류를 반환합니다.
        val completed = TestBrowser(port).post("/auth/login/code/complete", codeLogin(forUnknown.field("attemptId"), "123456"))
        assertThat(completed.statusCode()).isEqualTo(400)
        assertThat(completed.body()).contains("VERIFICATION_EXPIRED")
    }

    @Test
    @DisplayName("로그아웃하면 그 브라우저의 세션만 끝나고, 다른 기기는 그대로다")
    fun `logout ends this browser's session only`() {
        val email = signUp()
        val browser = TestBrowser(port)
        val otherDevice = TestBrowser(port)
        assertThat(browser.post("/auth/login", login(email, "correct horse battery")).statusCode()).isEqualTo(200)
        assertThat(otherDevice.post("/auth/login", login(email, "correct horse battery")).statusCode()).isEqualTo(200)
        val refreshToken = browser.cookie("refreshToken")!!

        val loggedOut = browser.post("/auth/logout", "")
        assertThat(loggedOut.statusCode()).isEqualTo(204)
        assertThat(browser.cookie("accessToken")).isNull()
        assertThat(browser.cookie("refreshToken")).isNull()

        // 쿠키를 삭제하지 않은 클라이언트가 이전 리프레시 토큰을 제출해도 거부합니다.
        assertThat(TestBrowser(port).postWithCookie("/auth/refresh", "refreshToken=$refreshToken").statusCode()).isEqualTo(401)
        assertThat(otherDevice.post("/auth/refresh", "").statusCode()).isEqualTo(200)

        // 비로그인 상태에서의 로그아웃 요청도 동일하게 204를 반환합니다.
        assertThat(TestBrowser(port).post("/auth/logout", "").statusCode()).isEqualTo(204)
    }

    private fun signUp(): String {
        val browser = TestBrowser(port)
        val email = "member-${UUID.randomUUID()}@contentria.com"
        val attemptId = browser.post("/auth/sign-up/start", """{"email":"$email","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""").field("attemptId")
        val completed = browser.post("/auth/sign-up/complete", completion(attemptId, codes.lastCodeFor(email), "correct horse battery"))
        check(completed.statusCode() == 201) { "Sign-up failed: ${completed.body()}" }
        return email
    }

    private fun codeLogin(attemptId: String, code: String) = """{"attemptId":"$attemptId","code":"$code"}"""

    private fun completion(attemptId: String, code: String, password: String) =
        """{"attemptId":"$attemptId","code":"$code","password":"$password"}"""

    private fun login(email: String, password: String) =
        """{"email":"$email","password":"$password","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}"""

    private fun wrongCodeFor(code: String) = if (code == "000000") "111111" else "000000"

    companion object {
        private const val MAX_FAILED_ATTEMPTS = 5

        private val UUID_PATTERN = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
    }
}
