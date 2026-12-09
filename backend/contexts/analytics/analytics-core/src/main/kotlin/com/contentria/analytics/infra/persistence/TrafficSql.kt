package com.contentria.analytics.infra.persistence

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Component
import java.sql.Timestamp
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/**
 * 대시보드 및 조회수 조회를 위한 읽기 전용 SQL 쿼리 모음입니다.
 * 하루에 대해 두 원천을 중복 사용하지 않으며, [since] 이후(오늘)는 방문 기록에서, 오늘 이전은 일별 통계에서 조회합니다.
 */
@Component
class TrafficSql(jdbc: JdbcTemplate) {

    private val named = NamedParameterJdbcTemplate(jdbc)

    /** [day]의 일별 통계가 배치로 집계되었는지 확인합니다. */
    fun hasStatisticsFor(day: LocalDate): Boolean = named.queryForObject(
        "SELECT EXISTS (SELECT 1 FROM analytics.daily_statistics WHERE stat_date = :day)",
        mapOf("day" to day),
        Boolean::class.java,
    ) ?: false

    /** [since] 이후 방문 기록에서 [blogId]의 실시간 방문자 수와 조회수를 조회합니다. */
    fun live(blogId: UUID, since: Instant): Counts = named.queryForObject(
        "SELECT count(DISTINCT visitor_key) AS visitors, count(*) AS views FROM analytics.visits WHERE blog_id = :blog AND visited_at >= :since",
        mapOf("blog" to blogId, "since" to Timestamp.from(since)),
    ) { rs, _ -> Counts(rs.getLong("visitors"), rs.getLong("views")) }!!

    /** `[from, to)` 구간의 방문 기록에서 [blogId]의 실시간 방문자 수와 조회수를 조회합니다. */
    fun liveRange(blogId: UUID, from: Instant, to: Instant): Counts = named.queryForObject(
        "SELECT count(DISTINCT visitor_key) AS visitors, count(*) AS views FROM analytics.visits " +
            "WHERE blog_id = :blog AND visited_at >= :from AND visited_at < :to",
        mapOf("blog" to blogId, "from" to Timestamp.from(from), "to" to Timestamp.from(to)),
    ) { rs, _ -> Counts(rs.getLong("visitors"), rs.getLong("views")) }!!

    /** `[from, to]` 기간의 블로그 일별 합계를 조회합니다. */
    fun days(blogId: UUID, from: LocalDate, to: LocalDate): Map<LocalDate, Counts> = named.query(
        "SELECT stat_date, visitors, views FROM analytics.daily_statistics " +
            "WHERE blog_id = :blog AND post_id IS NULL AND stat_date BETWEEN :from AND :to",
        mapOf("blog" to blogId, "from" to from, "to" to to),
    ) { rs, _ -> rs.getDate("stat_date").toLocalDate() to Counts(rs.getLong("visitors"), rs.getLong("views")) }.toMap()

    /** [today] 이전 모든 날짜에 대한 블로그 누적 합계를 조회합니다. */
    fun totalBefore(blogId: UUID, today: LocalDate): Counts = named.queryForObject(
        "SELECT coalesce(sum(visitors), 0) AS visitors, coalesce(sum(views), 0) AS views FROM analytics.daily_statistics " +
            "WHERE blog_id = :blog AND post_id IS NULL AND stat_date < :today",
        mapOf("blog" to blogId, "today" to today),
    ) { rs, _ -> Counts(rs.getLong("visitors"), rs.getLong("views")) }!!

    /** `[from, today)` 기간의 일별 통계와 [since] 이후 오늘의 방문 기록을 합산하여 조회수 상위 게시글을 조회합니다. */
    fun popular(blogId: UUID, from: LocalDate, today: LocalDate, since: Instant, limit: Int): List<Pair<UUID, Long>> = named.query(
        """
        SELECT post_id, sum(views) AS views FROM (
            SELECT post_id, views FROM analytics.daily_statistics
            WHERE blog_id = :blog AND post_id IS NOT NULL AND stat_date >= :from AND stat_date < :today
            UNION ALL
            SELECT post_id, count(*) AS views FROM analytics.visits
            WHERE blog_id = :blog AND post_id IS NOT NULL AND visited_at >= :since
            GROUP BY post_id
        ) counted
        GROUP BY post_id
        ORDER BY views DESC, post_id
        LIMIT :limit
        """.trimIndent(),
        mapOf("blog" to blogId, "from" to from, "today" to today, "since" to Timestamp.from(since), "limit" to limit),
    ) { rs, _ -> rs.getObject("post_id", UUID::class.java) to rs.getLong("views") }

    /** [today] 이전 일별 통계와 [since] 이후 방문 기록을 합산하여 게시글별 누적 조회수를 조회합니다. 기록이 없는 게시글은 결과에서 제외됩니다. */
    fun postViews(postIds: Set<UUID>, today: LocalDate, since: Instant): Map<UUID, Long> = named.query(
        """
        SELECT post_id, sum(views) AS views FROM (
            SELECT post_id, views FROM analytics.daily_statistics WHERE post_id IN (:posts) AND stat_date < :today
            UNION ALL
            SELECT post_id, count(*) AS views FROM analytics.visits WHERE post_id IN (:posts) AND visited_at >= :since GROUP BY post_id
        ) counted
        GROUP BY post_id
        """.trimIndent(),
        mapOf("posts" to postIds, "today" to today, "since" to Timestamp.from(since)),
    ) { rs, _ -> rs.getObject("post_id", UUID::class.java) to rs.getLong("views") }.toMap()

    /** [since] 이후 플랫폼 전체 실시간 순방문자 수와 조회수를 조회합니다. */
    fun platformLive(since: Instant): Counts = named.queryForObject(
        "SELECT count(DISTINCT visitor_key) AS visitors, count(*) AS views FROM analytics.visits WHERE visited_at >= :since",
        mapOf("since" to Timestamp.from(since)),
    ) { rs, _ -> Counts(rs.getLong("visitors"), rs.getLong("views")) }!!

    /** `[from, to)` 구간의 플랫폼 전체 실시간 순방문자 수와 조회수를 조회합니다. */
    fun platformLiveRange(from: Instant, to: Instant): Counts = named.queryForObject(
        "SELECT count(DISTINCT visitor_key) AS visitors, count(*) AS views FROM analytics.visits " +
            "WHERE visited_at >= :from AND visited_at < :to",
        mapOf("from" to Timestamp.from(from), "to" to Timestamp.from(to)),
    ) { rs, _ -> Counts(rs.getLong("visitors"), rs.getLong("views")) }!!

    /** `[from, to]` 기간의 플랫폼 전체 일별 합계를 블로그 전체 행(`post_id IS NULL`) 기준으로 조회합니다. */
    fun platformDays(from: LocalDate, to: LocalDate): Map<LocalDate, Counts> = named.query(
        "SELECT stat_date, coalesce(sum(visitors), 0) AS visitors, coalesce(sum(views), 0) AS views " +
            "FROM analytics.daily_statistics WHERE post_id IS NULL AND stat_date BETWEEN :from AND :to GROUP BY stat_date",
        mapOf("from" to from, "to" to to),
    ) { rs, _ -> rs.getDate("stat_date").toLocalDate() to Counts(rs.getLong("visitors"), rs.getLong("views")) }.toMap()

    /** [today] 이전 모든 날짜에 대한 플랫폼 전체 누적 합계를 조회합니다. */
    fun platformTotalBefore(today: LocalDate): Counts = named.queryForObject(
        "SELECT coalesce(sum(visitors), 0) AS visitors, coalesce(sum(views), 0) AS views " +
            "FROM analytics.daily_statistics WHERE post_id IS NULL AND stat_date < :today",
        mapOf("today" to today),
    ) { rs, _ -> Counts(rs.getLong("visitors"), rs.getLong("views")) }!!

    data class Counts(val visitors: Long, val views: Long) {
        operator fun plus(other: Counts) = Counts(visitors + other.visitors, views + other.views)

        companion object {
            val ZERO = Counts(0, 0)
        }
    }
}
