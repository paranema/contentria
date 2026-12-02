package com.contentria.notification.infra.persistence

import com.contentria.notification.domain.notification.Notification
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID

/**
 * 진행 중인 트랜잭션 안에서 JDBC 배치로 다수의 알림을 한 번에 저장합니다 (docs/contexts/notification/02-implementation.md, 이벤트).
 * 할당된 ID를 가진 엔티티를 JPA로 저장할 때 발생하는 개별 조회 비용을 피하며,
 * 유니크 제약(동일 이벤트·동일 수신자)에 걸리는 중복 행은 인박스 다음의 2차 방어선으로 건너뜁니다.
 */
@Component
class NotificationWriter(private val jdbc: JdbcTemplate) {

    fun insertAll(notifications: List<Notification>) {
        if (notifications.isEmpty()) return
        jdbc.batchUpdate(INSERT, notifications, BATCH_SIZE) { statement, n ->
            statement.setObject(1, n.id)
            statement.setObject(2, n.recipientId)
            statement.setString(3, n.kind.name)
            statement.setObject(4, n.postId)
            statement.setObject(5, n.blogId)
            statement.setObject(6, n.commentId)
            statement.setObject(7, n.actorId)
            statement.setObject(8, n.coffeeChatId)
            statement.setObject(9, n.sourceEventId)
            statement.setTimestamp(10, Timestamp.from(n.createdAt))
        }
    }

    /** [recipientId]의 아직 읽지 않은 모든 알림을 단일 쿼리로 읽음 처리합니다 (흐름 3의 6번). */
    fun markAllRead(recipientId: UUID, at: Instant): Int =
        jdbc.update(
            "UPDATE notification.notifications SET read_at = ? WHERE recipient_id = ? AND read_at IS NULL",
            Timestamp.from(at), recipientId,
        )

    /** 읽음 여부와 관계없이 [before] 이전에 생성된 알림을 일괄 삭제합니다 (01-rules, 보존 기간). */
    fun deleteMadeBefore(before: Instant): Int =
        jdbc.update("DELETE FROM notification.notifications WHERE created_at < ?", Timestamp.from(before))

    private companion object {
        const val BATCH_SIZE = 500
        const val INSERT = "INSERT INTO notification.notifications " +
            "(id, recipient_id, kind, post_id, blog_id, comment_id, actor_id, coffee_chat_id, source_event_id, created_at) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT ON CONSTRAINT uq_notifications_event_recipient DO NOTHING"
    }
}
