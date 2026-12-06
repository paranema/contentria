package com.contentria.app.api

import com.contentria.app.api.FakeOidcProvider.Identity
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.server.LocalServerPort
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.UUID

/** 네이티브 모바일 앱용 `/auth/mobile` 토큰 발급·갱신·로그아웃과 Bearer 인증 흐름을 검증합니다. */
class MobileAuthIntegrationTest : ApiIntegrationTest() {

    @LocalServerPort
    private var port: Int = 0

    @Autowired
    private lateinit var codes: RecordingCodeSender

    private val rawClient = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build()

    @Test
    @DisplayName("모바일 이메일 가입과 로그인은 쿠키 없이 JSON으로 토큰 쌍을 반환하고, Bearer 헤더로 보호 API에 접근할 수 있다")
    fun `mobile sign-up and login issue bearer tokens without cookies`() {
        val email = "mobile-${UUID.randomUUID()}@example.com"
        val password = "password123!"

        val startResponse = postJson("/auth/mobile/sign-up/start", """{"email":"$email"}""")
        assertThat(startResponse.statusCode()).isEqualTo(202)
        val attemptId = startResponse.field("attemptId")
        val code = codes.lastCodeFor(email)

        val completeResponse = postJson(
            "/auth/mobile/sign-up/complete",
            """{"attemptId":"$attemptId","code":"$code","password":"$password"}""",
        )
        assertThat(completeResponse.statusCode()).isEqualTo(201)
        assertThat(completeResponse.headers().allValues("Set-Cookie")).isEmpty()

        val signUpAccessToken = completeResponse.field("accessToken")
        val signUpRefreshToken = completeResponse.field("refreshToken")
        assertThat(signUpAccessToken).isNotBlank()
        assertThat(signUpRefreshToken).isNotBlank()

        val profileWithBearer = getWithBearer("/me/profile", signUpAccessToken)
        assertThat(profileWithBearer.statusCode()).isEqualTo(200)

        val loginResponse = postJson("/auth/mobile/login", """{"email":"$email","password":"$password"}""")
        assertThat(loginResponse.statusCode()).isEqualTo(200)
        assertThat(loginResponse.headers().allValues("Set-Cookie")).isEmpty()

        val loginAccessToken = loginResponse.field("accessToken")
        assertThat(getWithBearer("/me/profile", loginAccessToken).statusCode()).isEqualTo(200)
    }

    @Test
    @DisplayName("모바일 리프레시는 토큰을 회전시켜 새 토큰 쌍을 발급하며, 유예 구간 내 동시 요청에는 동일한 새 토큰을 반환한다")
    fun `mobile refresh rotates refresh token and serves grace window`() {
        val email = "mobile-refresh-${UUID.randomUUID()}@example.com"
        val initialSession = signUpMobile(email)
        val firstRefreshToken = initialSession.field("refreshToken")

        val refreshed = postJson("/auth/mobile/refresh", """{"refreshToken":"$firstRefreshToken"}""")
        assertThat(refreshed.statusCode()).isEqualTo(200)
        assertThat(refreshed.headers().allValues("Set-Cookie")).isEmpty()

        val newAccessToken = refreshed.field("accessToken")
        val newRefreshToken = refreshed.field("refreshToken")
        assertThat(newRefreshToken).isNotEqualTo(firstRefreshToken)
        assertThat(getWithBearer("/me/profile", newAccessToken).statusCode()).isEqualTo(200)

        // 유예 구간 내 동시 요청은 로그아웃 대신 동일한 회전 토큰을 반환합니다.
        val concurrent = postJson("/auth/mobile/refresh", """{"refreshToken":"$firstRefreshToken"}""")
        assertThat(concurrent.statusCode()).isEqualTo(200)
        assertThat(concurrent.field("refreshToken")).isEqualTo(newRefreshToken)
    }

    @Test
    @DisplayName("모바일 로그아웃은 세션을 종료해 해당 리프레시 토큰으로 재발급할 수 없게 만든다")
    fun `mobile logout invalidates refresh token`() {
        val email = "mobile-logout-${UUID.randomUUID()}@example.com"
        val session = signUpMobile(email)
        val refreshToken = session.field("refreshToken")

        val logoutResponse = postJson("/auth/mobile/logout", """{"refreshToken":"$refreshToken"}""")
        assertThat(logoutResponse.statusCode()).isEqualTo(204)

        val refreshAfterLogout = postJson("/auth/mobile/refresh", """{"refreshToken":"$refreshToken"}""")
        assertThat(refreshAfterLogout.statusCode()).isEqualTo(401)
    }

    @Test
    @DisplayName("모바일 Google 소셜 로그인은 일회용 교환 코드를 딥링크로 전달하고, 교환한 Bearer 토큰으로 보호 API에 접근할 수 있다")
    fun `mobile google login exchanges one-time code for bearer tokens`() {
        val email = "mobile-google-${UUID.randomUUID()}@example.com"
        val identity = Identity(
            subject = "sub-${UUID.randomUUID()}",
            email = email,
            emailVerified = true,
            picture = "https://lh3.googleusercontent.com/a/mobile=s96-c",
        )
        val browser = TestBrowser(port)
        val redirectUri = "contentria://auth/callback"
        val callback = signInWithGoogleMobile(browser, identity, redirectUri)

        assertThat(callback.statusCode()).isEqualTo(200)
        assertThat(browser.cookie("accessToken")).isNull()
        val deepLink = Regex("""href="([^"]+)"""").find(callback.body())?.groupValues?.get(1)
        assertThat(deepLink).isNotNull().startsWith("$redirectUri?code=")

        val code = URLDecoder.decode(deepLink!!.substringAfter("code="), Charsets.UTF_8)
        val exchanged = postJson("/auth/mobile/social/exchange", """{"code":"$code"}""")
        assertThat(exchanged.statusCode()).isEqualTo(200)
        assertThat(exchanged.headers().allValues("Set-Cookie")).isEmpty()

        val accessToken = exchanged.field("accessToken")
        val profile = getWithBearer("/me/profile", accessToken)
        assertThat(profile.statusCode()).isEqualTo(200)
        assertThat(profile.field("email")).isEqualTo(email)

        // 일회용 코드는 재사용할 수 없습니다.
        val replayed = postJson("/auth/mobile/social/exchange", """{"code":"$code"}""")
        assertThat(replayed.statusCode()).isEqualTo(401)
    }

    @Test
    @DisplayName("허용되지 않은 스킴의 redirect_uri는 무시하고 기본 웹 로그인 성공 주소로 이동한다")
    fun `disallowed mobile redirect uri is ignored`() {
        val identity = Identity(
            subject = "sub-${UUID.randomUUID()}",
            email = "mobile-evil-${UUID.randomUUID()}@example.com",
            emailVerified = true,
        )
        val browser = TestBrowser(port)
        val callback = signInWithGoogleMobile(browser, identity, "https://evil.example.com/steal")

        assertThat(callback.statusCode()).isEqualTo(302)
        assertThat(callback.location()).isEqualTo(ApiTestEnvironment.LOGIN_SUCCESS_URL)
    }

    private fun signInWithGoogleMobile(
        browser: TestBrowser,
        identity: Identity,
        mobileRedirectUri: String,
    ): HttpResponse<String> {
        val google = ApiTestEnvironment.google
        val encoded = URLEncoder.encode(mobileRedirectUri, Charsets.UTF_8)
        val start = browser.get("/oauth2/authorization/google?redirect_uri=$encoded")
        assertThat(start.statusCode()).isEqualTo(302)

        val authorize = URI.create(start.location())
        val query = authorize.rawQuery.split('&').associate {
            it.substringBefore('=') to URLDecoder.decode(it.substringAfter('='), Charsets.UTF_8)
        }
        val code = google.issueCode(identity, nonce = query.getValue("nonce"))
        val state = URLEncoder.encode(query.getValue("state"), Charsets.UTF_8)
        return browser.getAbsolute("${query.getValue("redirect_uri")}?code=$code&state=$state")
    }

    private fun signUpMobile(email: String): HttpResponse<String> {
        val start = postJson("/auth/mobile/sign-up/start", """{"email":"$email"}""")
        assertThat(start.statusCode()).isEqualTo(202)
        val attemptId = start.field("attemptId")
        val code = codes.lastCodeFor(email)
        val complete = postJson(
            "/auth/mobile/sign-up/complete",
            """{"attemptId":"$attemptId","code":"$code","password":"password123!"}""",
        )
        assertThat(complete.statusCode()).isEqualTo(201)
        return complete
    }

    private fun postJson(path: String, json: String): HttpResponse<String> =
        rawClient.send(
            HttpRequest.newBuilder(URI.create("http://localhost:$port/api$path"))
                .header("Content-Type", "application/json")
                .header("X-Forwarded-For", "198.18.99.1")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build(),
            HttpResponse.BodyHandlers.ofString(),
        )

    private fun getWithBearer(path: String, token: String): HttpResponse<String> =
        rawClient.send(
            HttpRequest.newBuilder(URI.create("http://localhost:$port/api$path"))
                .header("Authorization", "Bearer $token")
                .GET()
                .build(),
            HttpResponse.BodyHandlers.ofString(),
        )
}
