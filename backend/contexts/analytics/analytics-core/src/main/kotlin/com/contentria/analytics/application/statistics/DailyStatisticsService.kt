package com.contentria.analytics.application.statistics

import com.contentria.analytics.infra.persistence.DailyStatisticsSql
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId

/**
 * 최근 완료된 [DAYS_AGAIN]일간의 일별 통계를 집계하고 보관 기간이 지난 방문 기록을 정리합니다 (docs/contexts/analytics/01-rules.md, 흐름 2).
 * 누락된 실행을 보완하기 위해 매 실행마다 최근 일자를 개별 트랜잭션으로 다시 집계합니다.
 */
@Service
class DailyStatisticsService(
    private val statistics: DailyStatisticsSql,
    private val transactions: TransactionTemplate,
    private val clock: Clock,
) {

    fun aggregateRecentDays(): DailyStatisticsReport {
        val now = clock.instant()
        val today = LocalDate.ofInstant(now, SEOUL)
        val rows = (1..DAYS_AGAIN).sumOf { back ->
            val day = today.minusDays(back.toLong())
            transactions.execute {
                statistics.aggregate(day, day.atStartOfDay(SEOUL).toInstant(), day.plusDays(1).atStartOfDay(SEOUL).toInstant(), now)
            }!!
        }
        val removed = transactions.execute { statistics.deleteVisitsBefore(now.minus(VISIT_RETENTION)) }!!
        return DailyStatisticsReport(rows, removed)
    }

    companion object {
        /** 재집계 대상 일수입니다 (01-rules, 흐름 2의 3번). */
        const val DAYS_AGAIN = 3

        /** 원본 방문 기록 보관 기간입니다 (01-rules, 처음 정하는 값). */
        val VISIT_RETENTION: Duration = Duration.ofDays(90)

        val SEOUL: ZoneId = ZoneId.of("Asia/Seoul")
    }
}

/** 집계되어 기록된 통계 행 수([rows])와 보관 기간 만료로 삭제된 방문 기록 수([removedVisits])입니다. */
data class DailyStatisticsReport(val rows: Int, val removedVisits: Int)
