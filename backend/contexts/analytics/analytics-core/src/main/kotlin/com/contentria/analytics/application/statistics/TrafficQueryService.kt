package com.contentria.analytics.application.statistics

import com.contentria.analytics.api.DailyTraffic
import com.contentria.analytics.api.GetBlogTrafficQuery
import com.contentria.analytics.api.GetPlatformTrafficQuery
import com.contentria.analytics.api.GetViewCountsQuery
import com.contentria.analytics.api.PlatformPageTraffic
import com.contentria.analytics.api.PostViews
import com.contentria.analytics.api.ReferrerTraffic
import com.contentria.analytics.api.TrafficSummary
import com.contentria.analytics.domain.visit.PlatformPageKey
import com.contentria.analytics.domain.visit.ReferrerSources
import com.contentria.analytics.infra.persistence.TrafficSql
import com.contentria.analytics.infra.persistence.TrafficSql.Counts
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

/**
 * 블로그 트래픽 및 조회수 조회를 수행합니다.
 * 오늘 데이터는 방문 기록에서, 과거 데이터는 일별 통계에서 조회합니다.
 * 자정 직후 등 어제 일별 통계 배치가 아직 완료되지 않은 구간에서는 어제에 한해 방문 기록으로 자동 폴백해 0으로 떨어지지 않도록 보정합니다.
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
        val yesterdayDate = today.minusDays(1)
        val cutoff = aggregatedUntil(today)
        val live = traffic.live(blogId, startOf(today))
        val yesterday = if (cutoff == today) {
            traffic.days(blogId, yesterdayDate, yesterdayDate).values.firstOrNull() ?: Counts.ZERO
        } else {
            traffic.liveRange(blogId, startOf(yesterdayDate), startOf(today))
        }
        val total = traffic.totalBefore(blogId, cutoff) + (if (cutoff == today) live else yesterday + live)
        return TrafficSummary(live.visitors, live.views, yesterday.visitors, yesterday.views, total.visitors, total.views)
    }

    @Transactional(readOnly = true)
    override fun trend(blogId: UUID, days: Int): List<DailyTraffic> {
        require(days in 1..MAX_DAYS) { "A trend covers 1 to $MAX_DAYS days" }
        val today = today()
        val yesterdayDate = today.minusDays(1)
        val cutoff = aggregatedUntil(today)
        val first = today.minusDays(days - 1L)
        val past = if (first < cutoff) traffic.days(blogId, first, cutoff.minusDays(1)) else emptyMap()
        val yesterdayLive = if (cutoff == yesterdayDate && first <= yesterdayDate) {
            traffic.liveRange(blogId, startOf(yesterdayDate), startOf(today))
        } else {
            null
        }
        val live = traffic.live(blogId, startOf(today))
        return (0 until days).map { first.plusDays(it.toLong()) }.map { day ->
            val counts = when {
                day == today -> live
                day == yesterdayDate && yesterdayLive != null -> yesterdayLive
                else -> past[day] ?: Counts.ZERO
            }
            DailyTraffic(day, counts.visitors, counts.views)
        }
    }

    @Transactional(readOnly = true)
    override fun popularPosts(blogId: UUID, days: Int, limit: Int): List<PostViews> {
        require(days in 1..MAX_DAYS) { "Popular posts cover 1 to $MAX_DAYS days" }
        val today = today()
        val from = today.minusDays(days - 1L)
        val cutoff = aggregatedUntil(today)
        val liveFrom = if (from > cutoff) from else cutoff
        return traffic.popular(blogId, from, liveFrom, startOf(liveFrom), limit).map { (post, views) -> PostViews(post, views) }
    }

    @Transactional(readOnly = true)
    override fun referrers(blogId: UUID, days: Int, limit: Int): List<ReferrerTraffic> {
        require(days in 1..MAX_DAYS) { "Referrers cover 1 to $MAX_DAYS days" }
        require(limit > 0) { "Limit must be positive" }
        val since = startOf(today().minusDays(days - 1L))
        return aggregateReferrers(traffic.blogReferrers(blogId, since), limit)
    }

    @Transactional(readOnly = true)
    override fun viewCounts(postIds: Set<UUID>): Map<UUID, Long> {
        if (postIds.isEmpty()) return emptyMap()
        val cutoff = aggregatedUntil(today())
        val counted = traffic.postViews(postIds, cutoff, startOf(cutoff))
        return postIds.associateWith { counted[it] ?: 0L }
    }

    @Transactional(readOnly = true)
    override fun platformSummary(): TrafficSummary {
        val today = today()
        val yesterdayDate = today.minusDays(1)
        val cutoff = aggregatedUntil(today)
        val live = traffic.platformLive(startOf(today))
        val yesterday = if (cutoff == today) {
            traffic.platformDays(yesterdayDate, yesterdayDate).values.firstOrNull() ?: Counts.ZERO
        } else {
            traffic.platformLiveRange(startOf(yesterdayDate), startOf(today))
        }
        val total = traffic.platformTotalBefore(cutoff) + (if (cutoff == today) live else yesterday + live)
        return TrafficSummary(live.visitors, live.views, yesterday.visitors, yesterday.views, total.visitors, total.views)
    }

    @Transactional(readOnly = true)
    override fun platformTrend(days: Int): List<DailyTraffic> {
        require(days in 1..MAX_DAYS) { "A trend covers 1 to $MAX_DAYS days" }
        val today = today()
        val yesterdayDate = today.minusDays(1)
        val cutoff = aggregatedUntil(today)
        val first = today.minusDays(days - 1L)
        val past = if (first < cutoff) traffic.platformDays(first, cutoff.minusDays(1)) else emptyMap()
        val yesterdayLive = if (cutoff == yesterdayDate && first <= yesterdayDate) {
            traffic.platformLiveRange(startOf(yesterdayDate), startOf(today))
        } else {
            null
        }
        val live = traffic.platformLive(startOf(today))
        return (0 until days).map { first.plusDays(it.toLong()) }.map { day ->
            val counts = when {
                day == today -> live
                day == yesterdayDate && yesterdayLive != null -> yesterdayLive
                else -> past[day] ?: Counts.ZERO
            }
            DailyTraffic(day, counts.visitors, counts.views)
        }
    }

    @Transactional(readOnly = true)
    override fun platformPageBreakdown(days: Int): List<PlatformPageTraffic> {
        require(days in 1..MAX_DAYS) { "Page breakdown covers 1 to $MAX_DAYS days" }
        val today = today()
        val from = today.minusDays(days - 1L)
        val cutoff = aggregatedUntil(today)
        val liveFrom = if (from > cutoff) from else cutoff
        val liveSince = startOf(liveFrom)
        val todayStart = startOf(today)

        val todayViews = traffic.platformPageTodayViews(todayStart)
        val periodCounts = traffic.platformPagePeriod(from, liveFrom, liveSince)
        val blogToday = traffic.allBlogsTodayViews(todayStart)
        val blogPeriod = traffic.allBlogsPeriod(from, liveFrom, liveSince)

        val platformItems = PlatformPageKey.entries.map { page ->
            val counts = periodCounts[page.key] ?: Counts.ZERO
            PlatformPageTraffic(
                pageKey = page.key,
                label = page.label,
                todayViews = todayViews[page.key] ?: 0L,
                periodVisitors = counts.visitors,
                periodViews = counts.views,
            )
        }
        val blogsItem = PlatformPageTraffic(
            pageKey = "blogs",
            label = "개인 블로그",
            todayViews = blogToday,
            periodVisitors = blogPeriod.visitors,
            periodViews = blogPeriod.views,
        )
        return (platformItems + blogsItem).sortedByDescending { it.periodViews }
    }

    @Transactional(readOnly = true)
    override fun platformReferrers(days: Int, limit: Int): List<ReferrerTraffic> {
        require(days in 1..MAX_DAYS) { "Referrers cover 1 to $MAX_DAYS days" }
        require(limit > 0) { "Limit must be positive" }
        val since = startOf(today().minusDays(days - 1L))
        return aggregateReferrers(traffic.platformReferrers(since), limit)
    }

    private fun aggregateReferrers(rows: List<TrafficSql.ReferrerCount>, limit: Int): List<ReferrerTraffic> {
        data class Acc(val source: ReferrerSources.Source, var views: Long = 0, var visitors: Long = 0)
        val grouped = linkedMapOf<String, Acc>()
        for (row in rows) {
            val source = ReferrerSources.classify(row.host)
            val acc = grouped.getOrPut(source.key) { Acc(source) }
            acc.views += row.views
            acc.visitors += row.visitors
        }
        return grouped.values
            .sortedWith(compareByDescending<Acc> { it.views }.thenByDescending { it.visitors }.thenBy { it.source.key })
            .take(limit)
            .map { ReferrerTraffic(it.source.key, it.source.label, it.source.category, it.views, it.visitors) }
    }

    /** 일별 통계 테이블에서 읽을 상한 날짜(exclusive)입니다. 어제 집계가 아직 없으면 어제부터 방문 기록에서 읽습니다. */
    private fun aggregatedUntil(today: LocalDate): LocalDate {
        val yesterday = today.minusDays(1)
        return if (traffic.hasStatisticsFor(yesterday)) today else yesterday
    }

    private fun today(): LocalDate = LocalDate.ofInstant(clock.instant(), DailyStatisticsService.SEOUL)

    private fun startOf(day: LocalDate) = day.atStartOfDay(DailyStatisticsService.SEOUL).toInstant()

    private companion object {
        /** 대시보드 조회가 허용하는 최대 일수입니다. */
        const val MAX_DAYS = 366
    }
}
