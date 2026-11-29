package com.contentria.app.api

import com.contentria.app.api.FakeOidcProvider.Identity
import com.contentria.member.application.required.AccountNotice
import com.contentria.member.domain.account.AuthProvider
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.server.LocalServerPort
import java.net.http.HttpResponse
import java.util.Base64
import java.util.UUID

/**
 * 실제 Spring Security OAuth2 필터 체인(state, nonce, PKCE, 서명된 인가 요청 쿠키, 코드 교환, RS256 ID 토큰 검증)을 통해
 * 소셜 로그인과 계정 연동·해제를 검증합니다(docs/contexts/member/01-rules.md, 흐름 2, 3, 4의 연동 해제).
 */
class SocialLoginIntegrationTest : ApiIntegrationTest() {

    @LocalServerPort
    private var port: Int = 0

    @Autowired
    private lateinit var codes: RecordingCodeSender

    @Autowired
    private lateinit var notices: RecordingNoticeSender

    private val google = ApiTestEnvironment.google

    @Test
    @DisplayName("처음 보는 신원은 가입하고, 같은 신원으로 다시 오면 같은 계정으로 로그인한다")
    fun `social sign-up, then sign-in`() {
        val identity = verifiedIdentity()
        val browser = TestBrowser(port)

        val callback = socialSignIn(browser, identity)
        assertThat(callback.statusCode()).isEqualTo(302)
        assertThat(callback.location()).isEqualTo(ApiTestEnvironment.LOGIN_SUCCESS_URL)
        assertThat(browser.cookie("accessToken")).isNotNull()

        val profile = browser.get("/me/profile")
        assertThat(profile.field("email")).isEqualTo(identity.email)
        assertThat(profile.field("displayName")).matches(".+_.+_\\d{4}")
        assertThat(profile.field("pictureUrl")).isEqualTo(identity.picture)
        assertThat(browser.get("/me/credentials").body()).isEqualTo("""{"providers":["GOOGLE"]}""")

        // PKCE code_verifier가 토큰 교환 요청에 포함되었는지 확인합니다.
        assertThat(google.tokenRequests.last()["code_verifier"]).isNotBlank()

        val again = TestBrowser(port)
        socialSignIn(again, identity.copy(picture = "https://lh3.googleusercontent.com/a/changed=s96-c"))
        val signedInAgain = again.get("/me/profile")
        assertThat(signedInAgain.field("accountId")).isEqualTo(profile.field("accountId"))
        assertThat(signedInAgain.field("pictureUrl")).isEqualTo(identity.picture)
    }

    @Test
    @DisplayName("공급자가 확인하지 않은 주소나 주소가 없는 신원은 계정을 만들지 않는다")
    fun `unverified or missing address is refused`() {
        val unverified = TestBrowser(port)
        val refused = socialSignIn(unverified, verifiedIdentity().copy(emailVerified = null))
        assertThat(refused.location()).isEqualTo("${ApiTestEnvironment.LOGIN_FAILURE_URL}?error=SOCIAL_EMAIL_NOT_VERIFIED")
        assertThat(unverified.cookie("accessToken")).isNull()

        val noEmail = socialSignIn(TestBrowser(port), Identity("sub-${UUID.randomUUID()}", email = null, emailVerified = null))
        assertThat(noEmail.location()).isEqualTo("${ApiTestEnvironment.LOGIN_FAILURE_URL}?error=SOCIAL_EMAIL_MISSING")
    }

    @Test
    @DisplayName("같은 주소의 계정이 있으면 자동으로 연동하고 안내 메일을 보낸다")
    fun `automatic linking to an email account`() {
        val email = "member-${UUID.randomUUID()}@contentria.com"
        val accountId = signUpWithEmail(email)

        val browser = TestBrowser(port)
        val picture = "https://lh3.googleusercontent.com/a/auto-linked=s96-c"
        val callback = socialSignIn(browser, Identity("sub-${UUID.randomUUID()}", email.uppercase(), emailVerified = true, picture = picture))

        assertThat(callback.location()).isEqualTo(ApiTestEnvironment.LOGIN_SUCCESS_URL)
        val profile = browser.get("/me/profile")
        assertThat(profile.field("accountId")).isEqualTo(accountId)
        assertThat(profile.field("pictureUrl")).isEqualTo(picture)
        assertThat(browser.get("/me/credentials").body()).isEqualTo("""{"providers":["EMAIL","GOOGLE"]}""")
        assertThat(notices.sentTo(email)).containsExactly(AccountNotice.SocialProviderLinked(AuthProvider.GOOGLE, automatic = true))
    }

    @Test
    @DisplayName("로그인한 상태에서 연동하면 주소가 달라도 연결되고, 해제하면 그 신원으로는 들어올 수 없다")
    fun `manual link and unlink`() {
        val email = "member-${UUID.randomUUID()}@contentria.com"
        val browser = TestBrowser(port)
        val accountId = signUpWithEmail(email, browser)
        val identity = verifiedIdentity()

        val linked = socialSignIn(browser, identity, intent = "link")
        assertThat(linked.location()).isEqualTo("${ApiTestEnvironment.LINK_RESULT_URL}?linked=true")
        assertThat(browser.get("/me/credentials").body()).isEqualTo("""{"providers":["EMAIL","GOOGLE"]}""")
        val linkedProfile = browser.get("/me/profile")
        assertThat(linkedProfile.field("email")).isEqualTo(email)
        assertThat(linkedProfile.field("pictureUrl")).isEqualTo(identity.picture)
        assertThat(notices.sentTo(email)).containsExactly(AccountNotice.SocialProviderLinked(AuthProvider.GOOGLE, automatic = false))

        val viaGoogle = TestBrowser(port)
        socialSignIn(viaGoogle, identity)
        assertThat(viaGoogle.get("/me/profile").field("accountId")).isEqualTo(accountId)

        // 연동 해제 시 다른 기기의 세션은 모두 종료되고, 해제한 브라우저는 새 세션을 발급받습니다.
        assertThat(browser.delete("/me/credentials/google").statusCode()).isEqualTo(200)
        assertThat(viaGoogle.post("/auth/refresh", "").statusCode()).isEqualTo(401)
        assertThat(browser.post("/auth/refresh", "").statusCode()).isEqualTo(200)
        assertThat(browser.get("/me/credentials").body()).isEqualTo("""{"providers":["EMAIL"]}""")
        assertThat(notices.sentTo(email)).endsWith(AccountNotice.SocialProviderUnlinked(AuthProvider.GOOGLE))
        assertThat(browser.delete("/me/credentials/google").body()).contains("PROVIDER_NOT_LINKED")

        // 이메일이 다른 신원은 연동 해제 후 소셜 로그인 시 새 계정으로 가입됩니다.
        val afterUnlink = TestBrowser(port)
        socialSignIn(afterUnlink, identity)
        assertThat(afterUnlink.get("/me/profile").field("accountId")).isNotEqualTo(accountId)
    }

    @Test
    @DisplayName("다른 계정이 쓰는 신원은 연동하지 않고, 로그인하지 않은 연동 요청은 거부한다")
    fun `link refusals`() {
        val taken = verifiedIdentity()
        socialSignIn(TestBrowser(port), taken)

        val browser = TestBrowser(port)
        signUpWithEmail("member-${UUID.randomUUID()}@contentria.com", browser)
        assertThat(socialSignIn(browser, taken, intent = "link").location())
            .isEqualTo("${ApiTestEnvironment.LINK_RESULT_URL}?error=SOCIAL_IDENTITY_TAKEN")

        val anonymous = TestBrowser(port)
        assertThat(socialSignIn(anonymous, verifiedIdentity(), intent = "link").location())
            .isEqualTo("${ApiTestEnvironment.LINK_RESULT_URL}?error=SIGN_IN_REQUIRED")
        assertThat(anonymous.cookie("accessToken")).isNull()
    }

    @Test
    @DisplayName("소셜 전용 계정은 마지막 자격증명을 해제할 수 없다")
    fun `the last credential stays`() {
        val browser = TestBrowser(port)
        socialSignIn(browser, verifiedIdentity())

        val response = browser.delete("/me/credentials/google")
        assertThat(response.statusCode()).isEqualTo(409)
        assertThat(response.body()).contains("LAST_CREDENTIAL")
        assertThat(browser.delete("/me/credentials/email").statusCode()).isEqualTo(404)
    }

    @Test
    @DisplayName("공급자의 키로 서명되지 않은 ID 토큰은 거부한다")
    fun `an ID token with a forged signature is refused`() {
        val browser = TestBrowser(port)
        val identity = verifiedIdentity()

        val callback = socialSignIn(browser, identity, forged = true)

        assertThat(callback.location()).isEqualTo("${ApiTestEnvironment.LOGIN_FAILURE_URL}?error=SOCIAL_LOGIN_FAILED")
        assertThat(browser.cookie("accessToken")).isNull()
        // 위조 토큰 요청으로는 계정이 생성되지 않았으므로 이후 정상 토큰으로 접근하면 신규 가입 처리됩니다.
        assertThat(socialSignIn(browser, identity).location()).isEqualTo(ApiTestEnvironment.LOGIN_SUCCESS_URL)
    }

    /**
     * 공격자가 본인 계정으로 연동을 시작한 뒤 인가 요청 쿠키의 대상 계정을 피해자 계정으로 변조하는 공격을 방어하는지 검증합니다.
     */
    @Test
    @DisplayName("인가 요청 쿠키의 연동 대상 계정을 바꾸면 콜백이 거부한다")
    fun `a rewritten linking account is refused`() {
        val victimEmail = "victim-${UUID.randomUUID()}@contentria.com"
        val victim = TestBrowser(port)
        val victimId = signUpWithEmail(victimEmail, victim)

        val attacker = TestBrowser(port)
        val attackerId = signUpWithEmail("attacker-${UUID.randomUUID()}@contentria.com", attacker)

        val callback = socialSignIn(attacker, verifiedIdentity(), intent = "link") {
            attacker.rewriteCookie("oauth2AuthRequest") { value ->
                val (payload, signature) = value.split('.')
                val json = Base64.getUrlDecoder().decode(payload).decodeToString()
                check(json.contains(attackerId)) { "The cookie should name the linking account" }
                val rewritten = Base64.getUrlEncoder().withoutPadding().encodeToString(json.replace(attackerId, victimId).toByteArray())
                "$rewritten.$signature"
            }
        }

        // 서명 검증에 실패한 쿠키는 연동 요청 여부조차 신뢰하지 않고 일반 로그인 실패 주소로 보냅니다.
        assertThat(callback.location()).isEqualTo("${ApiTestEnvironment.LOGIN_FAILURE_URL}?error=SOCIAL_LOGIN_FAILED")
        assertThat(victim.get("/me/credentials").body()).isEqualTo("""{"providers":["EMAIL"]}""")
        assertThat(notices.sentTo(victimEmail)).isEmpty()
    }

    private fun socialSignIn(
        browser: TestBrowser,
        identity: Identity,
        intent: String? = null,
        forged: Boolean = false,
        beforeCallback: () -> Unit = {},
    ): HttpResponse<String> = browser.signInWithGoogle(identity, intent, forged, beforeCallback)

    private fun signUpWithEmail(email: String, browser: TestBrowser = TestBrowser(port)): String {
        val attemptId = browser.post("/auth/sign-up/start", """{"email":"$email","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""").field("attemptId")
        val code = codes.lastCodeFor(email)
        val completed = browser.post("/auth/sign-up/complete", """{"attemptId":"$attemptId","code":"$code","password":"correct horse battery"}""")
        check(completed.statusCode() == 201) { "Sign-up failed: ${completed.body()}" }
        return completed.field("accountId")
    }

    private fun verifiedIdentity() =
        Identity(
            subject = "sub-${UUID.randomUUID()}",
            email = "social-${UUID.randomUUID()}@gmail.com",
            emailVerified = true,
            picture = "https://lh3.googleusercontent.com/a/avatar-${UUID.randomUUID()}=s96-c",
            name = "홍길동",
        )
}
