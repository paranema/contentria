package com.contentria.analytics.application.statistics

import com.contentria.analytics.infra.persistence.TrafficSql
import com.contentria.analytics.infra.persistence.TrafficSql.Counts
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

class TrafficQueryServiceTest {

    private val traffic: TrafficSql = mock(TrafficSql::class.java)
    private val today = LocalDate.of(2026, 12, 10)
    private val yesterday = today.minusDays(1)
    private val twoDaysAgo = today.minusDays(2)
    private val todayStart = today.atStartOfDay(DailyStatisticsService.SEOUL).toInstant()
    private val yesterdayStart = yesterday.atStartOfDay(DailyStatisticsService.SEOUL).toInstant()
    private val clock = Clock.fixed(todayStart.plusSeconds(120), DailyStatisticsService.SEOUL)
    private val service = TrafficQueryService(traffic, clock)

    @Test
    @DisplayName("자정 직후 어제 일별 통계가 아직 집계되지 않았으면 방문 기록으로 폴백해 어제·누적·트렌드를 정확히 반환한다")
    fun `falls back to visits for yesterday when daily statistics are not aggregated yet`() {
        val blogId = UUID.randomUUID()
        val postId = UUID.randomUUID()

        `when`(traffic.hasStatisticsFor(yesterday)).thenReturn(false)
        `when`(traffic.live(blogId, todayStart)).thenReturn(Counts(2, 5))
        `when`(traffic.liveRange(blogId, yesterdayStart, todayStart)).thenReturn(Counts(10, 25))
        `when`(traffic.totalBefore(blogId, yesterday)).thenReturn(Counts(100, 300))
        `when`(traffic.days(blogId, twoDaysAgo, twoDaysAgo)).thenReturn(mapOf(twoDaysAgo to Counts(7, 14)))
        `when`(traffic.postViews(setOf(postId), yesterday, yesterdayStart)).thenReturn(mapOf(postId to 42L))
        `when`(traffic.popular(blogId, twoDaysAgo, yesterday, yesterdayStart, 5)).thenReturn(listOf(postId to 30L))
        `when`(traffic.popular(blogId, today, today, todayStart, 5)).thenReturn(listOf(postId to 5L))

        val summary = service.summary(blogId)
        assertThat(summary.todayVisitors).isEqualTo(2)
        assertThat(summary.todayViews).isEqualTo(5)
        assertThat(summary.yesterdayVisitors).isEqualTo(10)
        assertThat(summary.yesterdayViews).isEqualTo(25)
        assertThat(summary.totalVisitors).isEqualTo(112)
        assertThat(summary.totalViews).isEqualTo(330)

        val trend = service.trend(blogId, 3)
        assertThat(trend.map { it.date to it.views }).containsExactly(
            twoDaysAgo to 14L,
            yesterday to 25L,
            today to 5L,
        )

        assertThat(service.viewCounts(setOf(postId))).containsEntry(postId, 42L)
        assertThat(service.popularPosts(blogId, 3, 5)).hasSize(1)
        assertThat(service.popularPosts(blogId, 1, 5)).hasSize(1)
    }

    @Test
    @DisplayName("어제 일별 통계 집계가 완료된 경우 방문 기록 범위 조회 없이 일별 통계를 사용한다")
    fun `uses daily statistics for yesterday when aggregated`() {
        val blogId = UUID.randomUUID()

        `when`(traffic.hasStatisticsFor(yesterday)).thenReturn(true)
        `when`(traffic.live(blogId, todayStart)).thenReturn(Counts(3, 6))
        `when`(traffic.days(blogId, yesterday, yesterday)).thenReturn(mapOf(yesterday to Counts(12, 24)))
        `when`(traffic.totalBefore(blogId, today)).thenReturn(Counts(112, 324))

        val summary = service.summary(blogId)
        assertThat(summary.yesterdayVisitors).isEqualTo(12)
        assertThat(summary.yesterdayViews).isEqualTo(24)
        assertThat(summary.totalVisitors).isEqualTo(115)
        assertThat(summary.totalViews).isEqualTo(330)

        verify(traffic, never()).liveRange(blogId, yesterdayStart, todayStart)
    }
}
