package com.contentria.publishing.adapter.required.messaging

import com.contentria.platform.messaging.OutboxWriter
import com.contentria.publishing.api.event.BlogDeleted
import com.contentria.publishing.application.required.BlogEvents
import com.contentria.publishing.domain.PublishingSchema
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component

/**
 * 블로그 이벤트를 `publishing.outbox_event` 테이블에 기록합니다.
 * platform/messaging의 릴레이가 블로그 ID를 키로 삼아 `publishing.blog` 토픽으로 발행합니다.
 */
@Component
class OutboxBlogEvents(jdbc: JdbcTemplate) : BlogEvents {

    private val outbox = OutboxWriter(jdbc, PublishingSchema.NAME)

    override fun deleted(event: BlogDeleted) {
        outbox.record(AGGREGATE, event.blogId, BlogDeleted.TYPE, BlogDeleted.VERSION, event, occurredAt = event.deletedAt)
    }

    private companion object {
        /** 스키마 이름과 결합되어 `publishing.blog` 토픽을 이룹니다. */
        const val AGGREGATE = "blog"
    }
}
