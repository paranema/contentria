package com.contentria.interaction.infra.messaging

import com.contentria.interaction.api.event.CommentAdded
import com.contentria.interaction.domain.InteractionSchema
import com.contentria.platform.messaging.OutboxWriter
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component

/**
 * 댓글 저장 트랜잭션 안에서 `interaction.outbox_event` 테이블에 댓글 이벤트를 기록합니다.
 * platform/messaging의 릴레이가 댓글 ID를 키로 하여 `interaction.comment` 토픽으로 발행합니다.
 */
@Component
class OutboxCommentEvents(jdbc: JdbcTemplate) {

    private val outbox = OutboxWriter(jdbc, InteractionSchema.NAME)

    fun added(event: CommentAdded) {
        outbox.record(AGGREGATE, event.commentId, CommentAdded.TYPE, CommentAdded.VERSION, event, occurredAt = event.addedAt)
    }

    private companion object {
        /** 스키마 이름과 결합되어 `interaction.comment` 토픽 이름을 이룹니다. */
        const val AGGREGATE = "comment"
    }
}
