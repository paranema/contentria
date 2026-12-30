package com.contentria.analytics.api

import java.time.LocalDate
import java.util.UUID

/**
 * 블로그 대시보드용 트래픽 지표를 조회합니다.
 * 날짜 기준은 한국 시간(KST)이며, 오늘 데이터는 실시간 방문 기록에서, 과거 데이터는 일별 통계에서 집계합니다.
 * 블로그 소유자 권한 검증은 호출자가 수행합니다.
 */
interface GetBlogTrafficQuery {

    fun summary(blogId: UUID): TrafficSummary

    /** 오늘을 포함한 최근 [days]일간의 일별 추이를 오래된 날짜순으로 반환합니다. 방문이 없는 날은 0으로 채웁니다. */
    fun trend(blogId: UUID, days: Int): List<DailyTraffic>

    /** 오늘을 포함한 최근 [days]일간 조회수가 높은 게시글을 내림차순으로 최대 [limit]개 반환합니다. */
    fun popularPosts(blogId: UUID, days: Int, limit: Int): List<PostViews>

    /** 오늘을 포함한 최근 [days]일간 블로그 유입 경로를 조회수 내림차순으로 최대 [limit]개 반환합니다. */
    fun referrers(blogId: UUID, days: Int, limit: Int): List<ReferrerTraffic>
}

data class TrafficSummary(
    val todayVisitors: Long,
    val todayViews: Long,
    val yesterdayVisitors: Long,
    val yesterdayViews: Long,
    val totalVisitors: Long,
    val totalViews: Long,
)

data class DailyTraffic(val date: LocalDate, val visitors: Long, val views: Long)

data class PostViews(val postId: UUID, val views: Long)

/** 각 게시글의 누적 조회수를 조회합니다 (01-rules, 흐름 4). 요청한 모든 ID에 대해 결과를 반환하며 기록이 없으면 0입니다. */
interface GetViewCountsQuery {
    fun viewCounts(postIds: Set<UUID>): Map<UUID, Long>
}

/**
 * 관리자 대시보드용 플랫폼 전체 트래픽 지표를 조회합니다.
 * 블로그 트래픽과 홈·큐레이션·채용 등 플랫폼 주요 메뉴 방문을 합산하여 산출합니다.
 */
interface GetPlatformTrafficQuery {
    fun platformSummary(): TrafficSummary
    fun platformTrend(days: Int): List<DailyTraffic>
    fun platformPageBreakdown(days: Int): List<PlatformPageTraffic>
    fun platformReferrers(days: Int, limit: Int): List<ReferrerTraffic>
}

data class PlatformPageTraffic(
    val pageKey: String,
    val label: String,
    val todayViews: Long,
    val periodVisitors: Long,
    val periodViews: Long,
)

data class ReferrerTraffic(
    val sourceKey: String,
    val label: String,
    val category: String,
    val views: Long,
    val visitors: Long,
)
