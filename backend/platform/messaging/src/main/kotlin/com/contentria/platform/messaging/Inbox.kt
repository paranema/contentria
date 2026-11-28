package com.contentria.platform.messaging

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.support.TransactionTemplate
import java.sql.Timestamp
import java.time.Clock
import java.util.UUID

/**
 * 소비 컨텍스트의 `<schema>.inbox_event` 테이블을 관리하여 멱등한 이벤트 처리를 보장합니다 (docs/architecture/03-context-integration.md, 소비자와 인박스).
 * 비즈니스 처리와 동일한 트랜잭션 안에서 수신 이력을 기록하므로, 중복 수신 시 재처리를 건너뛰고 처리 실패 시에는 기록도 함께 롤백되어 안전하게 재시도할 수 있습니다.
 */
class Inbox(
    private val jdbc: JdbcTemplate,
    private val transactions: TransactionTemplate,
    schema: String,
    private val clock: Clock,
) {

    private val insert = "INSERT INTO ${OutboxSource(schema).schema}.inbox_event (event_id, consumer, processed_at) " +
        "VALUES (?, ?, ?) ON CONFLICT DO NOTHING"

    /**
     * [consumer]가 [eventId]를 아직 처리하지 않은 경우에만 인박스 기록과 함께 단일 트랜잭션으로 [handle]을 실행하고 실행 여부를 반환합니다.
     * [handle] 내부의 리포지토리 작업도 동일한 트랜잭션에 참여합니다.
     */
    fun processOnce(eventId: UUID, consumer: String, handle: () -> Unit): Boolean = transactions.execute {
        val first = jdbc.update(insert, eventId, consumer, Timestamp.from(clock.instant())) == 1
        if (first) handle()
        first
    }!!
}
