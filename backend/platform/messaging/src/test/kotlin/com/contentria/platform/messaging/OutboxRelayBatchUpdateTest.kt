package com.contentria.platform.messaging

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.PreparedStatementSetter
import org.springframework.jdbc.core.RowMapper
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.TransactionStatus
import org.springframework.transaction.support.SimpleTransactionStatus
import org.springframework.transaction.support.TransactionTemplate
import java.sql.Array as SqlArray
import java.sql.Connection
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.sql.Timestamp
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

class OutboxRelayBatchUpdateTest {

    private val now = Instant.parse("2026-10-20T12:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)
    private val noopTransactions = TransactionTemplate(object : PlatformTransactionManager {
        override fun getTransaction(definition: TransactionDefinition?): TransactionStatus = SimpleTransactionStatus()
        override fun commit(status: TransactionStatus) {}
        override fun rollback(status: TransactionStatus) {}
    })

    private data class FakeRow(val id: UUID, val aggregateId: UUID)

    @Test
    fun `여러 이벤트를 발송하면 published_at 갱신 UPDATE를 한 번의 배치 쿼리로 실행한다`() {
        val rows = listOf(
            FakeRow(UUID.randomUUID(), UUID.randomUUID()),
            FakeRow(UUID.randomUUID(), UUID.randomUUID()),
            FakeRow(UUID.randomUUID(), UUID.randomUUID()),
        )
        val recorder = RecordingJdbcTemplate(rows)
        val sentKeys = mutableListOf<String>()
        val relay = OutboxRelay(
            jdbc = recorder,
            transactions = noopTransactions,
            sender = EventSender { _, key, _ -> sentKeys += key },
            sources = listOf(OutboxSource("probe")),
            clock = clock,
        )

        val count = relay.relayOnce()

        assertThat(count).isEqualTo(3)
        assertThat(sentKeys).hasSize(3)
        assertThat(recorder.updateCalls).hasSize(1)
        assertThat(recorder.updateCalls[0].sql).contains("WHERE id = ANY(?)")
        assertThat(recorder.updateCalls[0].updatedIds).containsExactlyElementsOf(rows.map { it.id })
        assertThat(recorder.updateCalls[0].publishedAt).isEqualTo(Timestamp.from(now))
    }

    @Test
    fun `중간 이벤트 전송이 실패하면 직전까지 성공한 ID만 단일 UPDATE로 갱신한다`() {
        val first = FakeRow(UUID.randomUUID(), UUID.randomUUID())
        val second = FakeRow(UUID.randomUUID(), UUID.randomUUID())
        val third = FakeRow(UUID.randomUUID(), UUID.randomUUID())
        val recorder = RecordingJdbcTemplate(listOf(first, second, third))
        val relay = OutboxRelay(
            jdbc = recorder,
            transactions = noopTransactions,
            sender = EventSender { _, key, _ ->
                check(key != second.aggregateId.toString()) { "broker down" }
            },
            sources = listOf(OutboxSource("probe")),
            clock = clock,
        )

        val count = relay.relayOnce()

        assertThat(count).isEqualTo(1)
        assertThat(recorder.updateCalls).hasSize(1)
        assertThat(recorder.updateCalls[0].updatedIds).containsExactly(first.id)
    }

    @Test
    fun `첫 번째 이벤트 전송이 실패하면 UPDATE 쿼리를 실행하지 않는다`() {
        val first = FakeRow(UUID.randomUUID(), UUID.randomUUID())
        val recorder = RecordingJdbcTemplate(listOf(first))
        val relay = OutboxRelay(
            jdbc = recorder,
            transactions = noopTransactions,
            sender = EventSender { _, _, _ -> error("broker down") },
            sources = listOf(OutboxSource("probe")),
            clock = clock,
        )

        val count = relay.relayOnce()

        assertThat(count).isEqualTo(0)
        assertThat(recorder.updateCalls).isEmpty()
    }

    private data class UpdateCall(
        val sql: String,
        val publishedAt: Timestamp?,
        val updatedIds: List<UUID>,
    )

    private inner class RecordingJdbcTemplate(
        private val rows: List<FakeRow>,
    ) : JdbcTemplate() {

        val updateCalls = mutableListOf<UpdateCall>()

        override fun <T : Any> queryForObject(sql: String, requiredType: Class<T>, vararg args: Any?): T? {
            @Suppress("UNCHECKED_CAST")
            return true as T
        }

        override fun <T> query(sql: String, rowMapper: RowMapper<T>): MutableList<T> {
            return rows.mapIndexed { idx, row ->
                val rs = mock(ResultSet::class.java)
                `when`(rs.getString("aggregate_type")).thenReturn("thing")
                `when`(rs.getObject("id", UUID::class.java)).thenReturn(row.id)
                `when`(rs.getString("event_type")).thenReturn("ThingHappened")
                `when`(rs.getInt("event_version")).thenReturn(1)
                `when`(rs.getTimestamp("occurred_at")).thenReturn(Timestamp.from(now))
                `when`(rs.getObject("aggregate_id", UUID::class.java)).thenReturn(row.aggregateId)
                `when`(rs.getString("payload")).thenReturn("{}")
                rowMapper.mapRow(rs, idx)!!
            }.toMutableList()
        }

        override fun update(sql: String, pss: PreparedStatementSetter?): Int {
            var capturedTimestamp: Timestamp? = null
            var capturedIds: List<UUID> = emptyList()

            val conn = mock(Connection::class.java)
            val sqlArray = mock(SqlArray::class.java)
            `when`(conn.createArrayOf(org.mockito.ArgumentMatchers.eq("uuid"), org.mockito.ArgumentMatchers.any()))
                .thenAnswer { inv ->
                    val elements = inv.getArgument<Array<Any>>(1)
                    capturedIds = elements.map { it as UUID }
                    sqlArray
                }

            val ps = mock(PreparedStatement::class.java)
            `when`(ps.connection).thenReturn(conn)
            `when`(ps.setTimestamp(org.mockito.ArgumentMatchers.eq(1), org.mockito.ArgumentMatchers.any()))
                .thenAnswer { inv ->
                    capturedTimestamp = inv.getArgument(1)
                    null
                }

            pss?.setValues(ps)
            updateCalls += UpdateCall(sql, capturedTimestamp, capturedIds)
            return capturedIds.size
        }
    }
}
