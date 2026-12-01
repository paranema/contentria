package com.contentria.app.api

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.server.LocalServerPort
import java.util.UUID

/**
 * 플랫폼 관리자 콘솔 API의 권한 검증, 시드 관리자 부트스트랩·보호, 회원 정지·권한 승격, 게시글 직권 비공개 전환을 검증합니다.
 */
class AdminConsoleIntegrationTest : ApiIntegrationTest() {

    @LocalServerPort
    private var port: Int = 0

    @Autowired
    private lateinit var codes: RecordingCodeSender

    @Test
    @DisplayName("일반 회원은 관리자 API에 접근할 수 없고(403), 시드 관리자 이메일은 가입 즉시 ADMIN 권한을 얻어 콘솔을 조회하고 회원·게시글을 제어한다")
    fun `seed admin bootstrap, role promotion, safety guards, and post moderation`() {
        val regular = TestBrowser(port)
        val regularEmail = "member-${UUID.randomUUID()}@contentria.com"
        val regularId = regular.signUpAsNewMember(codes, regularEmail)

        // 1. 일반 회원은 /admin/** 호출 시 403으로 차단됩니다.
        assertThat(regular.get("/admin/overview").statusCode()).isEqualTo(403)
        assertThat(TestBrowser(port).get("/admin/overview").statusCode()).isEqualTo(401)

        // 일반 회원이 블로그를 개설하고 게시글을 발행합니다.
        val blogSlug = "blog-${UUID.randomUUID().toString().take(8)}"
        check(regular.post("/blogs", """{"slug":"$blogSlug","title":"일반 블로거"}""").statusCode() == 201)
        val postId = UUID.fromString(
            regular.post("/blogs/$blogSlug/posts", """{"title":"관리 대상 글","body":"본문 내용","categoryId":null}""").field("postId"),
        )
        check(regular.post("/posts/$postId/publish", "").statusCode() == 200)

        // 2. 시드 관리자 이메일로 가입(또는 기존 시드 계정 로그인)하면 자동으로 ADMIN 권한을 획득합니다.
        val seedAdmin = signInOrSignUpSeedAdmin()
        val myProfile = seedAdmin.get("/me/profile")
        assertThat(myProfile.statusCode()).isEqualTo(200)
        assertThat(myProfile.body()).contains("\"ADMIN\"")
        val seedAdminId = UUID.fromString(myProfile.field("accountId"))

        // 3. 플랫폼 현황 홈 조회
        val overview = seedAdmin.get("/admin/overview?range=2weeks")
        assertThat(overview.statusCode()).isEqualTo(200)
        assertThat(overview.body()).contains("\"members\":", "\"publishing\":", "\"traffic\":", "\"trend\":")

        // 4. 자가 정지 및 자가 관리자 권한 해제 차단
        assertThat(seedAdmin.post("/admin/members/$seedAdminId/suspend", "").statusCode()).isEqualTo(400)
        assertThat(seedAdmin.post("/admin/members/$seedAdminId/revoke-admin", "").statusCode()).isEqualTo(400)

        // 5. 다른 회원을 관리자로 승격하면 기존 액세스 토큰(재로그인·토큰 갱신 전) 상태에서도 즉시 콘솔에 접근할 수 있고,
        // 시드 관리자를 정지·해제하려 하면 403으로 차단됨을 확인합니다.
        val promoted = seedAdmin.post("/admin/members/$regularId/grant-admin", "")
        assertThat(promoted.statusCode()).isEqualTo(200)
        assertThat(promoted.body()).contains("\"ADMIN\"")

        assertThat(regular.get("/admin/overview").statusCode()).isEqualTo(200)
        assertThat(regular.post("/admin/members/$seedAdminId/suspend", "").statusCode()).isEqualTo(403)
        assertThat(regular.post("/admin/members/$seedAdminId/revoke-admin", "").statusCode()).isEqualTo(403)

        // 6. 관리자 권한 회수 시 기발급 액세스 토큰 요청도 즉시 403으로 차단되고, 리프레시 토큰도 폐기됩니다.
        val revoked = seedAdmin.post("/admin/members/$regularId/revoke-admin", "")
        assertThat(revoked.statusCode()).isEqualTo(200)
        assertThat(regular.get("/admin/overview").statusCode()).isEqualTo(403)
        assertThat(regular.post("/auth/refresh", "").statusCode()).isEqualTo(401)

        // 7. 회원 계정 정지 및 복구
        val suspended = seedAdmin.post("/admin/members/$regularId/suspend", "")
        assertThat(suspended.statusCode()).isEqualTo(200)
        assertThat(suspended.field("status")).isEqualTo("SUSPENDED")

        val reinstated = seedAdmin.post("/admin/members/$regularId/reinstate", "")
        assertThat(reinstated.statusCode()).isEqualTo(200)
        assertThat(reinstated.field("status")).isEqualTo("ACTIVE")

        // 8. 게시글 비공개 전환: 관리자가 숨긴 글은 블로거 대시보드에서 hiddenByAdmin=true로 표시되고 작성자 임의 재공개가 403으로 차단됩니다.
        val hidden = seedAdmin.post("/admin/posts/$postId/hide", "")
        assertThat(hidden.statusCode()).isEqualTo(200)
        assertThat(hidden.field("status")).isEqualTo("PRIVATE")
        assertThat(hidden.body()).contains("\"hiddenByAdmin\":true")
        assertThat(TestBrowser(port).get("/blogs/$blogSlug/posts/${hidden.field("slug")}").statusCode()).isEqualTo(404)

        val ownerPostsWhileHidden = regular.get("/me/blogs/$blogSlug/posts")
        assertThat(ownerPostsWhileHidden.statusCode()).isEqualTo(200)
        assertThat(ownerPostsWhileHidden.body()).contains("\"hiddenByAdmin\":true")

        val authorRepublishAttempt = regular.post("/posts/$postId/republish", "")
        assertThat(authorRepublishAttempt.statusCode()).isEqualTo(403)
        assertThat(authorRepublishAttempt.field("code")).isEqualTo("POST_HIDDEN_BY_ADMIN")

        // 관리자가 다시 공개하면 잠금이 해제되어 공개 상태와 hiddenByAdmin=false로 복원됩니다.
        val republished = seedAdmin.post("/admin/posts/$postId/republish", "")
        assertThat(republished.statusCode()).isEqualTo(200)
        assertThat(republished.field("status")).isEqualTo("PUBLISHED")
        assertThat(republished.body()).contains("\"hiddenByAdmin\":false")
    }

    private fun signInOrSignUpSeedAdmin(): TestBrowser {
        val browser = TestBrowser(port)
        val email = ApiTestEnvironment.SEED_ADMIN_EMAIL
        val exists = ApiTestEnvironment.row("select id from member.accounts where email = ?", email) != null
        if (!exists) {
            browser.signUpAsNewMember(codes, email)
            return browser
        }
        val attemptId = browser.post(
            "/auth/login/code/start",
            """{"email":"$email","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""",
        ).field("attemptId")
        val completed = browser.post(
            "/auth/login/code/complete",
            """{"attemptId":"$attemptId","code":"${codes.lastCodeFor(email)}"}""",
        )
        check(completed.statusCode() == 200) { "Code login failed: ${completed.body()}" }
        return browser
    }
}
