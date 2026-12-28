package com.contentria.analytics.infra.persistence

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import java.sql.Timestamp
import java.time.Instant
import java.time.LocalDate

/**
 * SQL로 일별 통계를 직접 집계하고 기록합니다.
 * 하루치 데이터는 수천 건의 행을 한 번에 재계산하므로 별도 엔티티를 로드하지 않습니다.
 */
@Component
class DailyStatisticsSql(private val jdbc: JdbcTemplate) {

    /**
     * `[from, to)` 구간의 방문 기록을 [day] 일자의 통계로 집계하여 블로그 전체 합계 행과 각 게시글별 행을 덮어씁니다.
     * 블로그 홈 방문은 블로그 전체 합계에만 포함되며, 전체 합계 행과의 충돌을 막기 위해 HAVING 절로 홈 단독 그룹을 제거합니다.
     * 기록된 행 수를 반환합니다.
     */
    fun aggregate(day: LocalDate, from: Instant, to: Instant, at: Instant): Int {
        val blogRows = jdbc.update(
            """
            INSERT INTO analytics.daily_statistics (blog_id, post_id, stat_date, visitors, views, aggregated_at)
            SELECT blog_id, post_id, ?, count(DISTINCT visitor_key), count(*), ?
            FROM analytics.visits
            WHERE visited_at >= ? AND visited_at < ?
            GROUP BY GROUPING SETS ((blog_id, post_id), (blog_id))
            HAVING GROUPING(post_id) = 1 OR post_id IS NOT NULL
            ON CONFLICT ON CONSTRAINT uq_daily_statistics_blog_post_date
            DO UPDATE SET visitors = EXCLUDED.visitors, views = EXCLUDED.views, aggregated_at = EXCLUDED.aggregated_at
            """.trimIndent(),
            day, Timestamp.from(at), Timestamp.from(from), Timestamp.from(to),
        )
        val platformRows = jdbc.update(
            """
            INSERT INTO analytics.platform_daily_statistics (page_key, stat_date, visitors, views, aggregated_at)
            SELECT page_key, ?, count(DISTINCT visitor_key), count(*), ?
            FROM analytics.platform_visits
            WHERE visited_at >= ? AND visited_at < ?
            GROUP BY page_key
            ON CONFLICT ON CONSTRAINT uq_platform_daily_statistics_page_date
            DO UPDATE SET visitors = EXCLUDED.visitors, views = EXCLUDED.views, aggregated_at = EXCLUDED.aggregated_at
            """.trimIndent(),
            day, Timestamp.from(at), Timestamp.from(from), Timestamp.from(to),
        )
        return blogRows + platformRows
    }

    /** 기준 시각 이전의 오래된 방문 기록을 삭제하고 삭제된 행 수를 반환합니다 (01-rules, 흐름 2의 4번). */
    fun deleteVisitsBefore(before: Instant): Int {
        val ts = Timestamp.from(before)
        val blogDeleted = jdbc.update("DELETE FROM analytics.visits WHERE visited_at < ?", ts)
        val platformDeleted = jdbc.update("DELETE FROM analytics.platform_visits WHERE visited_at < ?", ts)
        return blogDeleted + platformDeleted
    }
}
