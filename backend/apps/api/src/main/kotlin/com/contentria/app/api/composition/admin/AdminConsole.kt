package com.contentria.app.api.composition.admin

import com.contentria.analytics.api.DailyTraffic
import com.contentria.analytics.api.GetPlatformTrafficQuery
import com.contentria.analytics.api.GetViewCountsQuery
import com.contentria.analytics.api.PlatformPageTraffic
import com.contentria.analytics.api.ReferrerTraffic
import com.contentria.analytics.api.TrafficSummary
import com.contentria.app.api.composition.dashboard.DashboardRange
import com.contentria.member.api.AdminAccountBrief
import com.contentria.member.api.AdminMemberFilter
import com.contentria.member.api.AdminMemberItem
import com.contentria.member.api.GetAdminMembersQuery
import com.contentria.member.api.ManageMemberAccountUseCase
import com.contentria.member.api.MemberPlatformSummary
import com.contentria.publishing.api.AdminBlogSummary
import com.contentria.publishing.api.AdminPostFilter
import com.contentria.publishing.api.AdminPostItem
import com.contentria.publishing.api.GetAdminPublishingQuery
import com.contentria.publishing.api.ModeratePostUseCase
import com.contentria.publishing.api.PublishingPlatformSummary
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/**
 * 회원·출판·분석 컨텍스트의 공개 포트를 조합해 플랫폼 관리자 콘솔 데이터를 구성합니다.
 */
@Component
class AdminConsole(
    private val members: GetAdminMembersQuery,
    private val manageMembers: ManageMemberAccountUseCase,
    private val publishing: GetAdminPublishingQuery,
    private val moderatePosts: ModeratePostUseCase,
    private val traffic: GetPlatformTrafficQuery,
    private val viewCounts: GetViewCountsQuery,
    private val clock: Clock,
) {

    fun overview(range: DashboardRange): AdminOverviewView {
        val now = clock.instant()
        val recentSince = now.minus(Duration.ofDays(RECENT_MEMBER_DAYS))
        val todayStart = LocalDate.ofInstant(now, SEOUL).atStartOfDay(SEOUL).toInstant()

        val memberSummary = members.summary(recentSince)
        val publishingSummary = publishing.summary(todayStart)
        val trafficSummary = traffic.platformSummary()
        val trend = traffic.platformTrend(range.days)
        val pageBreakdown = traffic.platformPageBreakdown(range.days)
        val referrers = traffic.platformReferrers(range.days, REFERRERS_LIMIT)

        val recentMemberItems = enrichMembers(members.recentMembers(RECENT_ITEMS_LIMIT))
        val recentPostPage = publishing.listPosts(AdminPostFilter(status = "PUBLISHED"), 0, RECENT_ITEMS_LIMIT)
        val recentPostItems = enrichPosts(recentPostPage.items)

        return AdminOverviewView(
            members = memberSummary,
            publishing = publishingSummary,
            traffic = trafficSummary,
            trend = trend,
            pageBreakdown = pageBreakdown,
            referrers = referrers,
            recentMembers = recentMemberItems,
            recentPosts = recentPostItems,
        )
    }

    fun listMembers(query: String?, status: String?, adminOnly: Boolean, page: Int, size: Int): AdminMemberListView {
        val memberPage = members.listMembers(
            filter = AdminMemberFilter(query = query, status = status, adminOnly = adminOnly),
            page = page,
            size = size,
        )
        return AdminMemberListView(
            items = enrichMembers(memberPage.items),
            page = memberPage.page,
            totalItems = memberPage.totalItems,
            totalPages = memberPage.totalPages,
        )
    }

    fun suspendMember(actorId: UUID, targetAccountId: UUID): AdminMemberView =
        enrichMember(manageMembers.suspend(actorId, targetAccountId))

    fun reinstateMember(actorId: UUID, targetAccountId: UUID): AdminMemberView =
        enrichMember(manageMembers.reinstate(actorId, targetAccountId))

    fun grantAdmin(actorId: UUID, targetAccountId: UUID): AdminMemberView =
        enrichMember(manageMembers.grantAdmin(actorId, targetAccountId))

    fun revokeAdmin(actorId: UUID, targetAccountId: UUID): AdminMemberView =
        enrichMember(manageMembers.revokeAdmin(actorId, targetAccountId))

    fun listPosts(query: String?, status: String?, page: Int, size: Int): AdminPostListView {
        val postPage = publishing.listPosts(
            filter = AdminPostFilter(query = query, status = status),
            page = page,
            size = size,
        )
        return AdminPostListView(
            items = enrichPosts(postPage.items),
            page = postPage.page,
            totalItems = postPage.totalItems,
            totalPages = postPage.totalPages,
        )
    }

    fun hidePost(postId: UUID): AdminPostView = enrichPost(moderatePosts.hidePost(postId))

    fun republishPost(postId: UUID): AdminPostView = enrichPost(moderatePosts.republishPost(postId))

    fun listBlogs(query: String?, page: Int, size: Int): AdminBlogListView {
        val blogPage = publishing.listBlogs(query = query, page = page, size = size)
        val ownerMap = members.profilesOf(blogPage.items.map { it.ownerId }.toSet())
        val items = blogPage.items.map { blog ->
            val owner = ownerMap[blog.ownerId]
            AdminBlogView(
                blogId = blog.blogId,
                slug = blog.slug,
                title = blog.title,
                description = blog.description,
                ownerId = blog.ownerId,
                ownerDisplayName = owner?.displayName ?: "알 수 없음",
                ownerEmail = owner?.email ?: "",
                ownerStatus = owner?.status ?: "UNKNOWN",
                publishedPostCount = blog.publishedPostCount,
                privatePostCount = blog.privatePostCount,
                createdAt = blog.createdAt,
            )
        }
        return AdminBlogListView(
            items = items,
            page = blogPage.page,
            totalItems = blogPage.totalItems,
            totalPages = blogPage.totalPages,
        )
    }

    private fun enrichMembers(items: List<AdminMemberItem>): List<AdminMemberView> {
        if (items.isEmpty()) return emptyList()
        val blogsByOwner = publishing.blogsOfOwners(items.map { it.accountId }.toSet())
        return items.map { item -> item.toView(blogsByOwner[item.accountId].orEmpty()) }
    }

    private fun enrichMember(item: AdminMemberItem): AdminMemberView {
        val blogs = publishing.blogsOfOwners(setOf(item.accountId))[item.accountId].orEmpty()
        return item.toView(blogs)
    }

    private fun enrichPosts(items: List<AdminPostItem>): List<AdminPostView> {
        if (items.isEmpty()) return emptyList()
        val authorMap = members.profilesOf(items.map { it.authorId }.toSet())
        val viewsByPost = viewCounts.viewCounts(items.map { it.postId }.toSet())
        return items.map { item ->
            item.toView(authorMap[item.authorId], viewsByPost[item.postId] ?: 0L)
        }
    }

    private fun enrichPost(item: AdminPostItem): AdminPostView {
        val author = members.profilesOf(setOf(item.authorId))[item.authorId]
        val views = viewCounts.viewCounts(setOf(item.postId))[item.postId] ?: 0L
        return item.toView(author, views)
    }

    private fun AdminMemberItem.toView(blogs: List<AdminBlogSummary>) = AdminMemberView(
        accountId = accountId,
        email = email,
        displayName = displayName,
        pictureUrl = pictureUrl,
        status = status,
        roles = roles,
        providers = providers,
        seedAdmin = seedAdmin,
        blogs = blogs,
        createdAt = createdAt,
    )

    private fun AdminPostItem.toView(author: AdminAccountBrief?, views: Long) = AdminPostView(
        postId = postId,
        blogId = blogId,
        blogSlug = blogSlug,
        blogTitle = blogTitle,
        authorId = authorId,
        authorDisplayName = author?.displayName ?: "알 수 없음",
        title = title,
        summary = summary,
        slug = slug,
        status = status,
        hiddenByAdmin = hiddenByAdmin,
        hasVideo = hasVideo,
        views = views,
        publishedAt = publishedAt,
        updatedAt = updatedAt,
    )

    private companion object {
        val SEOUL: ZoneId = ZoneId.of("Asia/Seoul")
        const val RECENT_MEMBER_DAYS = 7L
        const val RECENT_ITEMS_LIMIT = 5
        const val REFERRERS_LIMIT = 10
    }
}

data class AdminOverviewView(
    val members: MemberPlatformSummary,
    val publishing: PublishingPlatformSummary,
    val traffic: TrafficSummary,
    val trend: List<DailyTraffic>,
    val pageBreakdown: List<PlatformPageTraffic>,
    val referrers: List<ReferrerTraffic>,
    val recentMembers: List<AdminMemberView>,
    val recentPosts: List<AdminPostView>,
)

data class AdminMemberView(
    val accountId: UUID,
    val email: String,
    val displayName: String,
    val pictureUrl: String?,
    val status: String,
    val roles: Set<String>,
    val providers: Set<String>,
    val seedAdmin: Boolean,
    val blogs: List<AdminBlogSummary>,
    val createdAt: Instant,
)

data class AdminMemberListView(
    val items: List<AdminMemberView>,
    val page: Int,
    val totalItems: Long,
    val totalPages: Int,
)

data class AdminPostView(
    val postId: UUID,
    val blogId: UUID,
    val blogSlug: String,
    val blogTitle: String,
    val authorId: UUID,
    val authorDisplayName: String,
    val title: String,
    val summary: String,
    val slug: String,
    val status: String,
    val hiddenByAdmin: Boolean,
    val hasVideo: Boolean,
    val views: Long,
    val publishedAt: Instant?,
    val updatedAt: Instant,
)

data class AdminPostListView(
    val items: List<AdminPostView>,
    val page: Int,
    val totalItems: Long,
    val totalPages: Int,
)

data class AdminBlogView(
    val blogId: UUID,
    val slug: String,
    val title: String,
    val description: String?,
    val ownerId: UUID,
    val ownerDisplayName: String,
    val ownerEmail: String,
    val ownerStatus: String,
    val publishedPostCount: Long,
    val privatePostCount: Long,
    val createdAt: Instant,
)

data class AdminBlogListView(
    val items: List<AdminBlogView>,
    val page: Int,
    val totalItems: Long,
    val totalPages: Int,
)
