package com.contentria.coffeechat.adapter.required.persistence

import com.contentria.coffeechat.application.required.CanceledPendingSession
import com.contentria.coffeechat.application.required.CoffeeChatBlogCleanupWriter
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID

/** 삭제된 블로그의 커피챗 설정을 물리 삭제하고 대기(`PENDING`) 세션을 일괄 `CANCELED`로 전환합니다. */
@Component
class JdbcCoffeeChatBlogCleanupWriter(private val jdbc: JdbcTemplate) : CoffeeChatBlogCleanupWriter {

    override fun cleanUpForDeletedBlog(blogId: UUID, now: Instant): List<CanceledPendingSession> {
        jdbc.update("DELETE FROM coffeechat.blog_settings WHERE blog_id = ?", blogId)
        val ts = Timestamp.from(now)
        return jdbc.query(
            "UPDATE coffeechat.sessions SET status = 'CANCELED', closed_at = ?, updated_at = ? " +
                "WHERE blog_id = ? AND status = 'PENDING' RETURNING id, host_id, guest_id",
            { rs, _ ->
                CanceledPendingSession(
                    sessionId = rs.getObject("id", UUID::class.java),
                    hostId = rs.getObject("host_id", UUID::class.java),
                    guestId = rs.getObject("guest_id", UUID::class.java),
                )
            },
            ts,
            ts,
            blogId,
        )
    }
}
