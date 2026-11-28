package com.contentria.shared.id

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.util.UUID
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CyclicBarrier

class IdsTest {

    @Test
    @DisplayName("RFC 9562의 UUID 버전 7, variant 2를 발급한다")
    fun `issues version 7 identifiers`() {
        val id = Ids.newId()

        assertThat(id.version()).isEqualTo(7)
        assertThat(id.variant()).isEqualTo(2)
    }

    @Test
    @DisplayName("연속 발급한 식별자는 서로 다르다")
    fun `successive identifiers are distinct`() {
        val ids = List(10_000) { Ids.newId() }

        assertThat(ids.toSet()).hasSize(ids.size)
    }

    @Test
    @DisplayName("선행 비트가 실제 발급 시각을 담는다")
    fun `the leading bits carry the wall clock time of issue`() {
        val before = System.currentTimeMillis()
        val id = Ids.newId()
        val after = System.currentTimeMillis()

        assertThat(millisOf(id)).isBetween(before, after)
    }

    /**
     * UUIDv7을 채택한 핵심 이유를 검증합니다. PostgreSQL은 `uuid` 값을 부호 없는 바이트 배열로 비교하여 기본 키 인덱스를 정렬하므로,
     * 이 순서대로 증가하는 식별자는 B-tree 우측 끝에 추가되어 페이지 분할과 랜덤 쓰기를 방지합니다.
     *
     * 대량 INSERT가 한 밀리초 안에 몰리더라도 순서가 역전되지 않아야 하므로 단순 정렬 여부가 아니라 엄격한 단조 증가를 검증합니다.
     */
    @Test
    @DisplayName("데이터베이스 인덱스가 보는 순서로 엄격히 증가한다. 같은 밀리초 안에서도 뒤집히지 않는다")
    fun `identifiers strictly increase in index order`() {
        val ids = List(10_000) { Ids.newId() }

        val outOfOrder = ids.zipWithNext().filter { (earlier, later) -> INDEX_ORDER.compare(earlier, later) >= 0 }

        assertThat(outOfOrder).isEmpty()
    }

    @Test
    @DisplayName("여러 스레드가 동시에 발급해도 충돌하지 않는다")
    fun `concurrent issuers never collide`() {
        val threadCount = 8
        val perThread = 2_000
        val issued = ConcurrentLinkedQueue<UUID>()
        val startTogether = CyclicBarrier(threadCount)

        val threads = List(threadCount) {
            Thread {
                startTogether.await()
                repeat(perThread) { issued.add(Ids.newId()) }
            }
        }
        threads.forEach { it.start() }
        threads.forEach { it.join() }

        assertThat(issued).hasSize(threadCount * perThread)
        assertThat(issued.toSet()).hasSize(threadCount * perThread)
    }

    private companion object {

        /** 상위 64비트부터 부호 없는 정수로 비교하는 PostgreSQL `uuid` 컬럼의 인덱스 정렬 기준입니다. */
        val INDEX_ORDER = Comparator<UUID> { left, right ->
            val high = left.mostSignificantBits.toULong().compareTo(right.mostSignificantBits.toULong())
            if (high != 0) high
            else left.leastSignificantBits.toULong().compareTo(right.leastSignificantBits.toULong())
        }
    }

    /** UUIDv7의 상위 48비트에 기록된 Unix 밀리초 타임스탬프를 추출합니다. */
    private fun millisOf(id: UUID): Long = id.mostSignificantBits ushr 16
}
