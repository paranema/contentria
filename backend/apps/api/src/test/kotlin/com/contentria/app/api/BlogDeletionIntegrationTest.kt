package com.contentria.app.api

import com.contentria.app.api.TestKafka.eventually
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.server.LocalServerPort
import java.util.UUID

/**
 * 소유자 블로그 영구 삭제 시 활성 커피챗 사전 차단, 3개 한도·슬러그 회수, 미디어 첨부 해제,
 * 상호작용(구독·댓글·좋아요) 및 커피챗(설정 삭제·대기 취소·종료 아카이브 보존) 비동기 정리를 검증합니다.
 */
class BlogDeletionIntegrationTest : ApiIntegrationTest() {

    @LocalServerPort
    private var port: Int = 0

    @Autowired
    private lateinit var codes: RecordingCodeSender

    @Test
    @DisplayName("진행 중인 커피챗이 있으면 삭제를 차단하고, 종료 후 삭제하면 한도·슬러그 회수와 타 컨텍스트 정리가 완료된다")
    fun `blocks active coffee chat then deletes blog and cleans up cross context data`() {
        val owner = TestBrowser(port)
        owner.signUpAsNewMember(codes)

        // 회원당 블로그 개설 한도(3개)를 모두 채웁니다.
        val targetSlug = newSlug()
        val targetCreated = owner.post("/blogs", """{"slug":"$targetSlug","title":"삭제할 블로그","description":"소개"}""")
        assertThat(targetCreated.statusCode()).isEqualTo(201)
        val targetBlogId = UUID.fromString(targetCreated.field("blogId"))

        repeat(2) {
            assertThat(owner.post("/blogs", """{"slug":"${newSlug()}","title":"유지할 블로그"}""").statusCode()).isEqualTo(201)
        }
        assertThat(owner.post("/blogs", """{"slug":"${newSlug()}","title":"초과 블로그"}""").statusCode()).isEqualTo(409)

        // 이미지가 첨부된 발행 글을 작성합니다.
        val image = owner.uploadPng()
        val draft = owner.post(
            "/blogs/$targetSlug/posts",
            """{"title":"첨부 이미지가 있는 글","body":"본문입니다. ![img](${image.url})"}""",
        )
        assertThat(draft.statusCode()).isEqualTo(201)
        val postId = UUID.fromString(draft.field("postId"))
        assertThat(owner.post("/posts/$postId/publish", "").statusCode()).isEqualTo(200)
        assertThat(count("media.media_attachments", "media_id = ?", image.id)).isEqualTo(1L)
        assertThat(
            ApiTestEnvironment.row("select unattached_since from media.media where id = ?", image.id)!!["unattached_since"],
        ).isNull()

        // 독자 1명이 구독·좋아요·댓글을 남기고 커피챗을 신청해 ACTIVE 상태로 대화를 시작합니다.
        owner.send(
            "PUT",
            "/me/blogs/$targetSlug/coffee-chat-setting",
            """{"enabled":true,"audience":"ANYONE","intro":"커피챗 환영합니다."}""",
        )

        val reader1 = TestBrowser(port).also { it.signUpAsNewMember(codes) }
        assertThat(reader1.send("PUT", "/blogs/$targetSlug/subscription", "").statusCode()).isEqualTo(204)
        assertThat(reader1.send("PUT", "/posts/$postId/like", "").statusCode()).isEqualTo(204)
        assertThat(reader1.post("/posts/$postId/comments", """{"body":"좋은 글 감사합니다."}""").statusCode()).isEqualTo(201)

        val activeChat = reader1.post(
            "/blogs/$targetSlug/coffee-chats",
            """{"originPostId":"$postId","applicationMessage":"안녕하세요, 글 관련해서 대화 나누고 싶습니다."}""",
        )
        assertThat(activeChat.statusCode()).isEqualTo(201)
        val activeSessionId = activeChat.field("sessionId")
        assertThat(owner.post("/me/coffee-chats/$activeSessionId/accept", "").statusCode()).isEqualTo(200)
        assertThat(owner.post("/me/coffee-chats/$activeSessionId/messages", """{"body":"반갑습니다!"}""").statusCode()).isEqualTo(201)

        // 독자 2명은 대기(PENDING) 상태의 커피챗 신청을 남깁니다.
        val reader2 = TestBrowser(port).also { it.signUpAsNewMember(codes) }
        val pendingChat = reader2.post(
            "/blogs/$targetSlug/coffee-chats",
            """{"applicationMessage":"대기 상태로 남아 있을 커피챗 신청입니다."}""",
        )
        assertThat(pendingChat.statusCode()).isEqualTo(201)
        val pendingSessionId = pendingChat.field("sessionId")

        // 타인의 삭제 시도는 403 NOT_BLOG_OWNER로 거부됩니다.
        val strangerDelete = reader1.delete("/me/blogs/$targetSlug")
        assertThat(strangerDelete.statusCode()).isEqualTo(403)
        assertThat(strangerDelete.field("code")).isEqualTo("NOT_BLOG_OWNER")

        // 진행 중(ACTIVE) 커피챗이 남아 있으면 소유자라도 409 ACTIVE_COFFEE_CHAT_EXISTS로 차단됩니다.
        val blockedDelete = owner.delete("/me/blogs/$targetSlug")
        assertThat(blockedDelete.statusCode()).isEqualTo(409)
        assertThat(blockedDelete.field("code")).isEqualTo("ACTIVE_COFFEE_CHAT_EXISTS")

        // 진행 중인 커피챗을 종료(COMPLETED)한 뒤 다시 삭제하면 204 No Content로 즉시 완료됩니다.
        assertThat(owner.post("/me/coffee-chats/$activeSessionId/complete", "").statusCode()).isEqualTo(200)
        val deleted = owner.delete("/me/blogs/$targetSlug")
        assertThat(deleted.statusCode()).isEqualTo(204)

        // 1. 출판 스키마의 블로그·카테고리 트리·카테고리·게시글·슬러그 이력이 모두 물리 삭제되었는지 확인합니다.
        assertThat(TestBrowser(port).get("/blogs/$targetSlug").statusCode()).isEqualTo(404)
        assertThat(count("publishing.blogs", "id = ?", targetBlogId)).isZero()
        assertThat(count("publishing.category_trees", "id = ?", targetBlogId)).isZero()
        assertThat(count("publishing.categories", "tree_id = ?", targetBlogId)).isZero()
        assertThat(count("publishing.posts", "blog_id = ?", targetBlogId)).isZero()
        assertThat(count("publishing.post_slugs", "blog_id = ?", targetBlogId)).isZero()

        // 2. 미디어 첨부(이미지) 연결이 즉시 해제되고 정리 대기 시각(unattached_since)이 기록되었는지 확인합니다.
        assertThat(count("media.media_attachments", "media_id = ?", image.id)).isZero()
        assertThat(
            ApiTestEnvironment.row("select unattached_since from media.media where id = ?", image.id)!!["unattached_since"],
        ).isNotNull()

        // 3. 회수된 @targetSlug 주소를 다른 회원이 즉시 사용할 수 있고, 소유자도 새 3번째 블로그를 개설할 수 있습니다.
        assertThat(reader2.post("/blogs", """{"slug":"$targetSlug","title":"새 주인의 블로그"}""").statusCode()).isEqualTo(201)
        assertThat(owner.post("/blogs", """{"slug":"${newSlug()}","title":"새 세 번째 블로그"}""").statusCode()).isEqualTo(201)

        // 4. 비동기 BlogDeleted 소비자가 구독·댓글·좋아요, 커피챗 설정, 대기 세션을 정리하고 종료 아카이브는 보존합니다.
        eventually {
            count("interaction.subscriptions", "blog_id = ?", targetBlogId) == 0L &&
                count("interaction.comments", "post_id = ?", postId) == 0L &&
                count("interaction.likes", "post_id = ?", postId) == 0L &&
                count("coffeechat.blog_settings", "blog_id = ?", targetBlogId) == 0L &&
                sessionStatus(UUID.fromString(pendingSessionId)) == "CANCELED"
        }

        // 종료된(COMPLETED) 커피챗 세션과 메시지는 읽기 전용 아카이브로 그대로 조회되며 블로그명은 '삭제된 블로그'로 안내됩니다.
        val archived = reader1.get("/me/coffee-chats/$activeSessionId")
        assertThat(archived.statusCode()).isEqualTo(200)
        assertThat(archived.field("status")).isEqualTo("COMPLETED")
        assertThat(archived.body()).contains("삭제된 블로그")
        assertThat(reader1.get("/me/coffee-chats/$activeSessionId/messages").body()).contains("반갑습니다!")
    }

    private fun count(table: String, where: String, arg: Any): Long =
        ApiTestEnvironment.row("select count(*) as c from $table where $where", arg)!!["c"] as Long

    private fun sessionStatus(sessionId: UUID): String? =
        ApiTestEnvironment.row("select status from coffeechat.sessions where id = ?", sessionId)?.get("status") as? String

    private fun newSlug() = "del-${UUID.randomUUID().toString().take(8)}"
}
