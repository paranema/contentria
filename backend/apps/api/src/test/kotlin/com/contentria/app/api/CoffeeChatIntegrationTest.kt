package com.contentria.app.api

import com.contentria.app.api.TestKafka.eventually
import com.contentria.coffeechat.application.provided.ExpirePendingCoffeeChatsUseCase
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.server.LocalServerPort
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.sql.Timestamp
import java.time.Duration
import java.time.Instant
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList

/** 커피챗 설정, 구독자 전용 신청, 수락·채팅·단독 종료, 실시간 SSE, 인앱 알림·메일, 자동 만료를 검증합니다. */
class CoffeeChatIntegrationTest : ApiIntegrationTest() {

    @LocalServerPort
    private var port: Int = 0

    @Autowired
    private lateinit var codes: RecordingCodeSender

    @Autowired
    private lateinit var mails: RecordingTransactionalMailSender

    @Autowired
    private lateinit var expirePending: ExpirePendingCoffeeChatsUseCase

    @Test
    @DisplayName("기본 비활성 상태에서는 신청이 거부되고, 구독자 전용 설정 시 구독한 독자만 신청할 수 있다")
    fun `enforces enabled flag and subscribers only option`() {
        val host = signedUpMember()
        val slug = createBlog(host.browser, "커리어 블로그")
        val guest = signedUpMember()

        val initialSetting = guest.browser.get("/blogs/$slug/coffee-chat-setting")
        assertThat(initialSetting.statusCode()).isEqualTo(200)
        assertThat(initialSetting.body()).contains("\"enabled\":false")

        val disabledAttempt = guest.browser.post(
            "/blogs/$slug/coffee-chats",
            """{"applicationMessage":"안녕하세요, 백엔드 커리어 관련해서 질문드리고 싶습니다."}""",
        )
        assertThat(disabledAttempt.statusCode()).isEqualTo(409)
        assertThat(disabledAttempt.field("code")).isEqualTo("COFFEE_CHAT_DISABLED")

        val updated = host.browser.send(
            "PUT",
            "/me/blogs/$slug/coffee-chat-setting",
            """{"enabled":true,"audience":"SUBSCRIBERS_ONLY","intro":"백엔드 아키텍처와 이직 이야기를 환영합니다."}""",
        )
        assertThat(updated.statusCode()).isEqualTo(200)

        val unsubscribedAttempt = guest.browser.post(
            "/blogs/$slug/coffee-chats",
            """{"applicationMessage":"안녕하세요, 백엔드 커리어 관련해서 질문드리고 싶습니다."}""",
        )
        assertThat(unsubscribedAttempt.statusCode()).isEqualTo(403)
        assertThat(unsubscribedAttempt.field("code")).isEqualTo("SUBSCRIPTION_REQUIRED")

        assertThat(guest.browser.send("PUT", "/blogs/$slug/subscription", "").statusCode()).isEqualTo(204)

        val created = guest.browser.post(
            "/blogs/$slug/coffee-chats",
            """{"applicationMessage":"구독 완료했습니다! 백엔드 커리어 관련해서 질문드리고 싶습니다."}""",
        )
        assertThat(created.statusCode()).isEqualTo(201)
        assertThat(created.field("status")).isEqualTo("PENDING")
    }

    @Test
    @DisplayName("신청부터 수락, 양방향 채팅, 인앱 알림·메일 발송, 상담 마무리 후 읽기 전용 아카이브 및 재신청까지 동작한다")
    fun `full lifecycle with notifications emails and completion`() {
        val host = signedUpMember()
        val slug = createBlog(host.browser, "아키텍처 노트")
        val postId = publishPost(host.browser, slug, "모듈러 모놀리스 전환기")
        host.browser.send(
            "PUT",
            "/me/blogs/$slug/coffee-chat-setting",
            """{"enabled":true,"audience":"ANYONE","intro":"실무 아키텍처 고민 편하게 나눠요."}""",
        )

        val guest = signedUpMember()
        val created = guest.browser.post(
            "/blogs/$slug/coffee-chats",
            """{"originPostId":"$postId","applicationMessage":"모듈러 모놀리스 글을 감명 깊게 읽었습니다. 팀 도입 관련 조언을 구하고 싶습니다."}""",
        )
        assertThat(created.statusCode()).isEqualTo(201)
        val sessionId = created.field("sessionId")

        // 동일 블로그에 열려 있는 세션이 있으면 중복 신청을 차단하고 기존 세션 ID를 안내합니다.
        val duplicate = guest.browser.post(
            "/blogs/$slug/coffee-chats",
            """{"applicationMessage":"중복으로 한 번 더 신청을 시도하는 메시지입니다."}""",
        )
        assertThat(duplicate.statusCode()).isEqualTo(409)
        assertThat(duplicate.field("code")).isEqualTo("DUPLICATE_OPEN_SESSION")
        assertThat(duplicate.field("existingSessionId")).isEqualTo(sessionId)

        // 호스트의 미확인 커피챗 배지(1건)와 인앱 알림·안내 이메일 수신을 확인합니다.
        assertThat(host.browser.get("/me/coffee-chats/unread-count").body()).contains("\"count\":1")
        eventually {
            mails.sentTo(host.email).any { it.category == "COFFEE_CHAT_REQUESTED" } &&
                coffeeChatNotificationKinds(host.id, sessionId).contains("COFFEE_CHAT_REQUESTED")
        }

        // 호스트가 신청을 수락하면 ACTIVE로 전환되고 게스트에게 알림과 메일이 발송됩니다.
        val accepted = host.browser.post("/me/coffee-chats/$sessionId/accept", "")
        assertThat(accepted.statusCode()).isEqualTo(200)
        assertThat(accepted.field("status")).isEqualTo("ACTIVE")

        eventually {
            mails.sentTo(guest.email).any { it.category == "COFFEE_CHAT_ACCEPTED" } &&
                coffeeChatNotificationKinds(guest.id, sessionId).contains("COFFEE_CHAT_ACCEPTED")
        }

        // 화면 조합 조회에서 상대방 프로필, 창구 블로그, 연결 게시글 제목이 함께 반환됩니다.
        val detail = guest.browser.get("/me/coffee-chats/$sessionId")
        assertThat(detail.statusCode()).isEqualTo(200)
        assertThat(detail.body())
            .contains("\"viewerRole\":\"GUEST\"")
            .contains("\"slug\":\"$slug\"")
            .contains("모듈러 모놀리스 전환기")

        // 양방향 메시지 송수신 및 읽음 처리를 확인합니다.
        assertThat(
            guest.browser.post("/me/coffee-chats/$sessionId/messages", """{"body":"수락해주셔서 감사합니다! 첫 질문 드립니다."}""").statusCode(),
        ).isEqualTo(201)
        assertThat(host.browser.get("/me/coffee-chats/unread-count").body()).contains("\"count\":1")
        assertThat(host.browser.post("/me/coffee-chats/$sessionId/read", "").statusCode()).isEqualTo(204)
        assertThat(host.browser.get("/me/coffee-chats/unread-count").body()).contains("\"count\":0")

        assertThat(
            host.browser.post("/me/coffee-chats/$sessionId/messages", """{"body":"반갑습니다! 컨텍스트 분리 기준부터 말씀드릴게요."}""").statusCode(),
        ).isEqualTo(201)

        // 게스트가 '상담 마무리' 버튼으로 단독 완료 처리할 수 있습니다.
        val completed = guest.browser.post("/me/coffee-chats/$sessionId/complete", "")
        assertThat(completed.statusCode()).isEqualTo(200)
        assertThat(completed.field("status")).isEqualTo("COMPLETED")

        // 완료된 세션은 추가 메시지 전송이 차단되지만 이전 대화 이력은 그대로 조회됩니다.
        val afterClose = guest.browser.post("/me/coffee-chats/$sessionId/messages", """{"body":"종료 후 추가 메시지"}""")
        assertThat(afterClose.statusCode()).isEqualTo(409)

        val history = host.browser.get("/me/coffee-chats/$sessionId/messages")
        assertThat(history.statusCode()).isEqualTo(200)
        assertThat(history.body())
            .contains("수락해주셔서 감사합니다! 첫 질문 드립니다.")
            .contains("반갑습니다! 컨텍스트 분리 기준부터 말씀드릴게요.")

        // 기존 방이 종료되었으므로 동일 블로그에 새 커피챗 재신청이 가능합니다.
        val reopened = guest.browser.post(
            "/blogs/$slug/coffee-chats",
            """{"applicationMessage":"지난번 상담 덕분에 큰 도움이 되어 후속 질문 신청드립니다."}""",
        )
        assertThat(reopened.statusCode()).isEqualTo(201)
    }

    @Test
    @DisplayName("SSE 스트림을 구독 중인 참여자는 새 채팅 메시지를 실시간 이벤트로 수신한다")
    fun `sse stream pushes live messages`() {
        val host = signedUpMember()
        val slug = createBlog(host.browser, "실시간 테스트 블로그")
        host.browser.send("PUT", "/me/blogs/$slug/coffee-chat-setting", """{"enabled":true,"audience":"ANYONE"}""")

        val guest = signedUpMember()
        val sessionId = guest.browser.post(
            "/blogs/$slug/coffee-chats",
            """{"applicationMessage":"실시간 스트림 수신 테스트를 위한 커피챗 신청입니다."}""",
        ).field("sessionId")
        host.browser.post("/me/coffee-chats/$sessionId/accept", "")

        val lines = CopyOnWriteArrayList<String>()
        val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()
        val streamRequest = HttpRequest.newBuilder(URI.create("http://localhost:$port/api/me/coffee-chats/stream"))
            .header("Cookie", "accessToken=${host.browser.cookie("accessToken")}")
            .GET()
            .build()

        val future = client.sendAsync(streamRequest, HttpResponse.BodyHandlers.ofLines())
            .thenAccept { response ->
                response.body().limit(8).forEach { line -> lines.add(line) }
            }

        eventually { lines.any { it.contains("event:connected") } }

        guest.browser.post("/me/coffee-chats/$sessionId/messages", """{"body":"실시간 SSE 메시지 도착 확인!"}""")

        eventually { lines.any { it.contains("실시간 SSE 메시지 도착 확인!") } }
        future.cancel(true)
    }

    @Test
    @DisplayName("7일 응답 기한이 지난 PENDING 세션은 만료 작업 실행 시 EXPIRED 상태로 전환된다")
    fun `overdue pending sessions expire automatically`() {
        val host = signedUpMember()
        val slug = createBlog(host.browser, "만료 검증 블로그")
        host.browser.send("PUT", "/me/blogs/$slug/coffee-chat-setting", """{"enabled":true,"audience":"ANYONE"}""")

        val guest = signedUpMember()
        val sessionId = guest.browser.post(
            "/blogs/$slug/coffee-chats",
            """{"applicationMessage":"자동 만료 동작을 확인하기 위한 커피챗 신청서입니다."}""",
        ).field("sessionId")

        ApiTestEnvironment.execute(
            "UPDATE coffeechat.sessions SET expires_at = ? WHERE id = ?",
            Timestamp.from(Instant.now().minusSeconds(60)),
            UUID.fromString(sessionId),
        )

        val count = expirePending.expireOverdue()
        assertThat(count).isGreaterThanOrEqualTo(1)

        val detail = guest.browser.get("/me/coffee-chats/$sessionId")
        assertThat(detail.field("status")).isEqualTo("EXPIRED")
    }

    private data class SignedMember(val browser: TestBrowser, val id: UUID, val email: String)

    private fun signedUpMember(): SignedMember {
        val email = "cc-${UUID.randomUUID()}@contentria.com"
        val browser = TestBrowser(port)
        val id = browser.signUpAsNewMember(codes, email)
        return SignedMember(browser, id, email)
    }

    private fun createBlog(browser: TestBrowser, title: String): String {
        val slug = "cc-${UUID.randomUUID().toString().take(8)}"
        check(browser.post("/blogs", """{"slug":"$slug","title":"$title"}""").statusCode() == 201)
        return slug
    }

    private fun publishPost(browser: TestBrowser, slug: String, title: String): String {
        val id = browser.post("/blogs/$slug/posts", """{"title":"$title","body":"본문 내용입니다.","categoryId":null}""").field("postId")
        check(browser.post("/posts/$id/publish", "").statusCode() == 200)
        return id
    }

    private fun coffeeChatNotificationKinds(recipientId: UUID, sessionId: String): List<String> {
        val row = ApiTestEnvironment.row(
            "select string_agg(kind, ',') as kinds from notification.notifications where recipient_id = ? and coffee_chat_id = ?",
            recipientId,
            UUID.fromString(sessionId),
        )
        return (row?.get("kinds") as String?)?.split(',').orEmpty()
    }
}
