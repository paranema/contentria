package com.contentria.coffeechat.adapter.required.messaging

import com.contentria.coffeechat.api.event.CoffeeChatAccepted
import com.contentria.coffeechat.api.event.CoffeeChatDeclined
import com.contentria.coffeechat.api.event.CoffeeChatRequested
import com.contentria.coffeechat.application.required.CoffeeChatEventsPort
import com.contentria.coffeechat.domain.CoffeeChatSchema
import com.contentria.platform.messaging.OutboxWriter
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component

/**
 * 커피챗 세션 이벤트를 `coffeechat.outbox_event` 테이블에 기록합니다.
 * 아웃박스 릴레이가 세션 ID를 키로 삼아 `coffeechat.session` 토픽으로 발행합니다.
 */
@Component
class OutboxCoffeeChatEvents(jdbc: JdbcTemplate) : CoffeeChatEventsPort {

    private val outbox = OutboxWriter(jdbc, CoffeeChatSchema.NAME)

    override fun requested(event: CoffeeChatRequested) {
        outbox.record(
            AGGREGATE,
            event.sessionId,
            CoffeeChatRequested.TYPE,
            CoffeeChatRequested.VERSION,
            event,
            occurredAt = event.requestedAt,
        )
    }

    override fun accepted(event: CoffeeChatAccepted) {
        outbox.record(
            AGGREGATE,
            event.sessionId,
            CoffeeChatAccepted.TYPE,
            CoffeeChatAccepted.VERSION,
            event,
            occurredAt = event.acceptedAt,
        )
    }

    override fun declined(event: CoffeeChatDeclined) {
        outbox.record(
            AGGREGATE,
            event.sessionId,
            CoffeeChatDeclined.TYPE,
            CoffeeChatDeclined.VERSION,
            event,
            occurredAt = event.declinedAt,
        )
    }

    private companion object {
        const val AGGREGATE = "session"
    }
}
