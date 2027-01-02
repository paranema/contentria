package com.contentria.platform.messaging

import org.slf4j.LoggerFactory
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.support.TransactionTemplate
import java.sql.ResultSet
import java.sql.Timestamp
import java.time.Clock
import java.time.Instant
import java.util.UUID

/**
 * 각 컨텍스트 아웃박스에 기록된 미발송 이벤트를 브로커로 전달합니다.
 * 미발송 행을 오래된 순서대로 조회하여 애그리거트 ID를 메시지 키로 삼아 `<schema>.<aggregate type>` 토픽으로 전송하고, 브로커 수신이 확인되면 발송 시각을 기록합니다.
 *
 * 여러 복제본이 실행되더라도 동일한 애그리거트 이벤트의 순서가 뒤섞이지 않도록, 아웃박스마다 트랜잭션 범위의 PostgreSQL advisory lock을 획득한 단일 인스턴스만 릴레이를 수행합니다.
 * 락을 획득하지 못한 인스턴스는 해당 주기를 건너뜁니다.
 *
 * 브로커 전송 직후 발송 시각 커밋 전에 장애가 발생하면 이벤트가 재전송될 수 있는 최소 1회(at-least-once) 전달 모델이며, 중복 수신은 소비자의 인박스에서 걸러냅니다.
 */
class OutboxRelay(
    private val jdbc: JdbcTemplate,
    private val transactions: TransactionTemplate,
    private val sender: EventSender,
    private val sources: List<OutboxSource>,
    private val clock: Clock,
) {

    private val log = LoggerFactory.getLogger(javaClass)

    /** 등록된 모든 아웃박스를 한 차례 순회하며 발송된 총 이벤트 수를 반환합니다. */
    fun relayOnce(): Int = sources.sumOf { relay(it) }

    /** [sentBefore] 이전에 발송 완료된 이벤트를 삭제하며, 미발송 이벤트는 경과 시간과 무관하게 유지합니다. */
    fun purge(sentBefore: Instant): Int = sources.sumOf { source ->
        jdbc.update("DELETE FROM ${source.schema}.outbox_event WHERE published_at < ?", Timestamp.from(sentBefore))
    }

    private fun relay(source: OutboxSource): Int = transactions.execute {
        val mine = jdbc.queryForObject("SELECT pg_try_advisory_xact_lock(hashtext(?))", Boolean::class.java, "outbox-relay:${source.schema}")
        if (mine != true) return@execute 0

        val sentIds = mutableListOf<UUID>()
        for (row in jdbc.query(unsent(source), ::toRow)) {
            try {
                sender.send("${source.schema}.${row.aggregateType}", row.envelope.aggregateId.toString(), row.envelope.toJson())
            } catch (e: Exception) {
                // 지금까지 전송된 건만 발송 완료로 유지하고 중단하며, 나머지는 다음 주기에 순서를 유지한 채 재전송합니다.
                log.warn("Outbox relay stopped at event {} of {}", row.envelope.eventId, source.schema, e)
                break
            }
            sentIds.add(row.envelope.eventId)
        }
        if (sentIds.isNotEmpty()) {
            markPublished(source, sentIds, Timestamp.from(clock.instant()))
        }
        sentIds.size
    }!!

    private fun markPublished(source: OutboxSource, ids: List<UUID>, publishedAt: Timestamp) {
        jdbc.update("UPDATE ${source.schema}.outbox_event SET published_at = ? WHERE id = ANY(?)") { ps ->
            ps.setTimestamp(1, publishedAt)
            ps.setArray(2, ps.connection.createArrayOf("uuid", ids.toTypedArray()))
        }
    }

    private fun unsent(source: OutboxSource) =
        "SELECT id, aggregate_type, aggregate_id, event_type, event_version, payload::text AS payload, occurred_at " +
            "FROM ${source.schema}.outbox_event WHERE published_at IS NULL ORDER BY occurred_at, id LIMIT $BATCH_SIZE"

    private fun toRow(rs: ResultSet, @Suppress("UNUSED_PARAMETER") rowNum: Int) = Row(
        aggregateType = rs.getString("aggregate_type"),
        envelope = EventEnvelope(
            eventId = rs.getObject("id", UUID::class.java),
            type = rs.getString("event_type"),
            version = rs.getInt("event_version"),
            occurredAt = rs.getTimestamp("occurred_at").toInstant(),
            aggregateId = rs.getObject("aggregate_id", UUID::class.java),
            payload = MessagingJson.mapper.readTree(rs.getString("payload")),
        ),
    )

    private class Row(val aggregateType: String, val envelope: EventEnvelope)

    private companion object {
        const val BATCH_SIZE = 100
    }
}
