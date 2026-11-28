package com.contentria.publishing.adapter.required.messaging

import com.contentria.platform.messaging.OutboxWriter
import com.contentria.publishing.api.event.PostDeleted
import com.contentria.publishing.api.event.PostPublished
import com.contentria.publishing.application.required.PostEvents
import com.contentria.publishing.domain.PublishingSchema
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import java.time.Clock

/**
 * 게시글 이벤트를 `publishing.outbox_event` 테이블에 기록합니다.
 * platform/messaging의 릴레이가 게시글 ID를 키로 삼아 `publishing.post` 토픽으로 발행합니다.
 */
@Component
class OutboxPostEvents(jdbc: JdbcTemplate, private val clock: Clock) : PostEvents {

    private val outbox = OutboxWriter(jdbc, PublishingSchema.NAME)

    override fun published(event: PostPublished) {
        outbox.record(AGGREGATE, event.postId, PostPublished.TYPE, PostPublished.VERSION, event, occurredAt = event.publishedAt)
    }

    override fun deleted(event: PostDeleted) {
        outbox.record(AGGREGATE, event.postId, PostDeleted.TYPE, PostDeleted.VERSION, event, occurredAt = clock.instant())
    }

    private companion object {
        /** 스키마 이름과 결합되어 `publishing.post` 토픽을 이룹니다. */
        const val AGGREGATE = "post"
    }
}
