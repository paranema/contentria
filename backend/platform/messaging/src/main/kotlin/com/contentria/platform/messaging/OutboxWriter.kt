package com.contentria.platform.messaging

import com.contentria.shared.id.Ids
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.support.TransactionSynchronizationManager
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID

/**
 * 진행 중인 비즈니스 트랜잭션 안에서 컨텍스트 고유 `<schema>.outbox_event` 테이블에 이벤트를 기록합니다 (docs/architecture/03-context-integration.md, 아웃박스).
 * Kafka로 직접 전송하지 않고 커밋 이후 릴레이가 발송하므로, 도메인 변경이 롤백되면 이벤트 기록도 함께 롤백됩니다.
 *
 * 공유 아웃박스 테이블을 두지 않고 컨텍스트마다 자신의 스키마에 바인딩된 전용 기록기를 사용하므로, 향후 별도 서비스로 분리할 때 스키마와 아웃박스를 그대로 이전할 수 있습니다.
 */
class OutboxWriter(
    private val jdbc: JdbcTemplate,
    schema: String,
) {

    private val insert = "INSERT INTO $schema.outbox_event " +
        "(id, aggregate_type, aggregate_id, event_type, event_version, payload, occurred_at) " +
        "VALUES (?, ?, ?, ?, ?, ?::jsonb, ?)"

    init {
        require(SCHEMA.matches(schema)) { "Not a schema name: $schema" }
    }

    /**
     * [aggregateType]으로 대상 토픽(`<schema>.<aggregateType>`)을 결정하고, 동일 애그리거트 이벤트의 순서를 보장하기 위해 [aggregateId]를 메시지 키로 사용합니다.
     * 기록된 이벤트 식별자를 반환합니다.
     */
    fun record(aggregateType: String, aggregateId: UUID, eventType: String, eventVersion: Int, payload: Any, occurredAt: Instant): UUID {
        // 트랜잭션 외부에서 호출하면 비즈니스 변경의 성공 여부와 무관하게 이벤트만 단독 커밋될 수 있으므로 차단합니다.
        check(TransactionSynchronizationManager.isActualTransactionActive()) { "An outbox event is recorded inside the transaction that makes the change" }
        val eventId = Ids.newId()
        jdbc.update(insert, eventId, aggregateType, aggregateId, eventType, eventVersion, MessagingJson.mapper.writeValueAsString(payload), Timestamp.from(occurredAt))
        return eventId
    }

    private companion object {
        val SCHEMA = Regex("^[a-z][a-z_]*$")
    }
}
