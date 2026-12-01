package com.contentria.analytics.application.statistics

import com.contentria.analytics.api.DailyTraffic
import com.contentria.analytics.api.GetBlogTrafficQuery
import com.contentria.analytics.api.GetPlatformTrafficQuery
import com.contentria.analytics.api.GetViewCountsQuery
import com.contentria.analytics.api.PostViews
import com.contentria.analytics.api.TrafficSummary
import com.contentria.analytics.infra.persistence.TrafficSql
import com.contentria.analytics.infra.persistence.TrafficSql.Counts
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

/**
 * 블로그 트래픽 및 조회수 조회를 수행합니다 (docs/contexts/analytics/01-rules.md, 흐름 3, 4).
 * 오늘 데이터는 방문 기록에서, 과거 데이터는 일별 통계에서 조회하며 아직 집계되지 않은 과거 일자는 0으로 반환됩니다.
 * 향후 네트워크 호출 분리를 고려하여 자체 읽기 전용 트랜잭션으로 동작합니다.
 */
@Service
class TrafficQueryService(
    private val traffic: TrafficSql,
    private val clock: Clock,
) : GetBlogTrafficQuery, GetViewCountsQuery, GetPlatformTrafficQuery {

    @Transactional(readOnly = true)
    override fun summary(blogId: UUID): TrafficSummary {
        val today = today()
        val live = traffic.live(blogId, startOf(today))
        val yesterday = traffic.days(blogId, today.minusDays(1), today.minusDays(1)).values.firstOrNull() ?: Counts.ZERO
        val total = traffic.totalBefore(blogId, today) + live
        return TrafficSummary(live.visitors, live.views, yesterday.visitors, yesterday.views, total.visitors, total.views)
    }

    @Transactional(readOnly = true)
    override fun trend(blogId: UUID, days: Int): List<DailyTraffic> {
        require(days in 1..MAX_DAYS) { "A trend covers 1 to $MAX_DAYS days" }
        val today = today()
        val first = today.minusDays(days - 1L)
        val past = traffic.days(blogId, first, today.minusDays(1))
        val live = traffic.live(blogId, startOf(today))
        return (0 until days).map { first.plusDays(it.toLong()) }.map { day ->
            val counts = if (day == today) live else past[day] ?: Counts.ZERO
            DailyTraffic(day, counts.visitors, counts.views)
        }
    }

    @Transactional(readOnly = true)
    override fun popularPosts(blogId: UUID, days: Int, limit: Int): List<PostViews> {
        require(days in 1..MAX_DAYS) { "Popular posts cover 1 to $MAX_DAYS days" }
        val today = today()
        return traffic.popular(blogId, today.minusDays(days - 1L), today, startOf(today), limit).map { (post, views) -> PostViews(post, views) }
    }

    @Transactional(readOnly = true)
    override fun viewCounts(postIds: Set<UUID>): Map<UUID, Long> {
        if (postIds.isEmpty()) return emptyMap()
        val today = today()
        val counted = traffic.postViews(postIds, today, startOf(today))
        return postIds.associateWith { counted[it] ?: 0L }
    }

    @Transactional(readOnly = true)
    override fun platformSummary(): TrafficSummary {
        val today = today()
        val live = traffic.platformLive(startOf(today))
        val yesterday = traffic.platformDays(today.minusDays(1), today.minusDays(1)).values.firstOrNull() ?: Counts.ZERO
        val total = traffic.platformTotalBefore(today) + live
        return TrafficSummary(live.visitors, live.views, yesterday.visitors, yesterday.views, total.visitors, total.views)
    }

    @Transactional(readOnly = true)
    override fun platformTrend(days: Int): List<DailyTraffic> {
        require(days in 1..MAX_DAYS) { "A trend covers 1 to $MAX_DAYS days" }
        val today = today()
        val first = today.minusDays(days - 1L)
        val past = traffic.platformDays(first, today.minusDays(1))
        val live = traffic.platformLive(startOf(today))
        return (0 until days).map { first.plusDays(it.toLong()) }.map { day ->
            val counts = if (day == today) live else past[day] ?: Counts.ZERO
            DailyTraffic(day, counts.visitors, counts.views)
        }
    }

    private fun today(): LocalDate = LocalDate.ofInstant(clock.instant(), DailyStatisticsService.SEOUL)

    private fun startOf(day: LocalDate) = day.atStartOfDay(DailyStatisticsService.SEOUL).toInstant()

    private companion object {
        /** 대시보드 조회가 허용하는 최대 일수입니다. */
        const val MAX_DAYS = 366
    }
}
