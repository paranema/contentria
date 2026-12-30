package com.contentria.app.api.composition.dashboard

import com.contentria.analytics.api.DailyTraffic
import com.contentria.analytics.api.GetBlogTrafficQuery
import com.contentria.analytics.api.ReferrerTraffic
import com.contentria.analytics.api.TrafficSummary
import com.contentria.publishing.api.GetBlogReferencesQuery
import com.contentria.publishing.api.GetPostOverviewsQuery
import org.springframework.stereotype.Component
import java.util.UUID

/**
 * 출판과 분석 컨텍스트를 조합해 블로그 대시보드를 구성합니다. 출판은 블로그 소유자와 글 정보를 제공하고 분석은 방문 수치를 제공합니다.
 */
@Component
class BlogDashboard(
    private val blogs: GetBlogReferencesQuery,
    private val posts: GetPostOverviewsQuery,
    private val traffic: GetBlogTrafficQuery,
) {

    fun of(requesterId: UUID, blogSlug: String, range: DashboardRange): DashboardView {
        // 다른 회원의 블로그는 존재하지 않는 블로그와 동일하게 처리합니다(흐름 3의 1번).
        val blog = blogs.getBlogBySlug(blogSlug)?.takeIf { it.ownerId == requesterId } ?: throw DashboardBlogNotFound()

        // 집계 이후 삭제된 인기 글은 제목이 없어 제외되므로 표시 개수보다 넉넉히 조회합니다.
        val ranked = traffic.popularPosts(blog.blogId, POPULAR_DAYS, POPULAR_SHOWN * 2)
        val titles = posts.getTitles(ranked.map { it.postId }.toSet())
        val popular = ranked.mapNotNull { entry ->
            titles[entry.postId]?.let { PopularPostView(it.postId, it.title, it.slug, entry.views) }
        }.take(POPULAR_SHOWN)

        return DashboardView(
            summary = traffic.summary(blog.blogId),
            trend = traffic.trend(blog.blogId, range.days),
            popularPosts = popular,
            referrers = traffic.referrers(blog.blogId, range.days, REFERRERS_LIMIT),
            publishedPosts = posts.countPublished(blog.blogId),
        )
    }

    private companion object {
        /** 최근 30일 기준 상위 5개 인기 글을 노출합니다(01-rules, 처음 정하는 값). */
        const val POPULAR_DAYS = 30
        const val POPULAR_SHOWN = 5
        const val REFERRERS_LIMIT = 10
    }
}

/** 대시보드 조회 기간 선택지입니다(01-rules, 처음 정하는 값). */
enum class DashboardRange(val value: String, val days: Int) {
    TWO_WEEKS("2weeks", 14),
    THIRTY_DAYS("30days", 30),
    NINETY_DAYS("90days", 90),
    ;

    companion object {
        fun of(value: String): DashboardRange = entries.firstOrNull { it.value == value } ?: throw InvalidDashboardRange()
    }
}

data class DashboardView(
    val summary: TrafficSummary,
    val trend: List<DailyTraffic>,
    val popularPosts: List<PopularPostView>,
    val referrers: List<ReferrerTraffic>,
    val publishedPosts: Long,
)

data class PopularPostView(val postId: UUID, val title: String, val slug: String, val views: Long)

class DashboardBlogNotFound : RuntimeException("No such blog of yours")

class InvalidDashboardRange : RuntimeException("The range is 2weeks, 30days or 90days")
