package com.contentria.app.api.composition.coffeechat

import com.contentria.coffeechat.api.CoffeeChatListFilter
import com.contentria.coffeechat.api.CoffeeChatSessionSummary
import com.contentria.coffeechat.api.GetMyCoffeeChatsQuery
import com.contentria.member.api.GetMemberProfilesQuery
import com.contentria.publishing.api.GetBlogReferencesQuery
import com.contentria.publishing.api.GetPostOverviewsQuery
import org.springframework.stereotype.Component
import java.time.Instant
import java.util.UUID

/**
 * 커피챗 세션 정보(`coffeechat-api`)에 상대방 공개 프로필(`member-api`)과
 * 창구 블로그·연결 게시글 정보(`publishing-api`)를 결합해 대화함 화면 모델을 구성합니다.
 */
@Component
class CoffeeChatComposition(
    private val coffeeChats: GetMyCoffeeChatsQuery,
    private val profiles: GetMemberProfilesQuery,
    private val blogs: GetBlogReferencesQuery,
    private val posts: GetPostOverviewsQuery,
) {

    fun list(accountId: UUID, filter: CoffeeChatListFilter, cursor: String?): MyCoffeeChatPageView {
        val page = coffeeChats.list(accountId, filter, cursor)
        return MyCoffeeChatPageView(
            items = enrich(accountId, page.items),
            nextCursor = page.nextCursor,
        )
    }

    fun get(accountId: UUID, sessionId: UUID): MyCoffeeChatItemView? {
        val summary = coffeeChats.get(accountId, sessionId) ?: return null
        return enrich(accountId, listOf(summary)).single()
    }

    private fun enrich(accountId: UUID, summaries: List<CoffeeChatSessionSummary>): List<MyCoffeeChatItemView> {
        if (summaries.isEmpty()) return emptyList()

        val counterpartIds = summaries.map { if (it.hostId == accountId) it.guestId else it.hostId }.toSet()
        val blogIds = summaries.map { it.blogId }.toSet()
        val postIds = summaries.mapNotNull { it.originPostId }.toSet()

        val profileMap = profiles.getProfiles(counterpartIds)
        val blogMap = blogs.getBlogs(blogIds)
        val postMap = if (postIds.isEmpty()) emptyMap() else posts.getTitles(postIds)

        return summaries.map { item ->
            val isHost = item.hostId == accountId
            val counterpartId = if (isHost) item.guestId else item.hostId
            val counterpart = profileMap[counterpartId]
            val blog = blogMap[item.blogId]
            val post = item.originPostId?.let { postMap[it] }

            MyCoffeeChatItemView(
                sessionId = item.sessionId,
                viewerRole = if (isHost) "HOST" else "GUEST",
                status = item.status,
                pricingType = item.pricingType,
                applicationMessage = item.applicationMessage,
                declineReason = item.declineReason,
                closedBy = item.closedBy,
                expiresAt = item.expiresAt,
                acceptedAt = item.acceptedAt,
                closedAt = item.closedAt,
                hostLastReadAt = item.hostLastReadAt,
                guestLastReadAt = item.guestLastReadAt,
                lastMessageAt = item.lastMessageAt,
                lastMessagePreview = item.lastMessagePreview,
                createdAt = item.createdAt,
                unread = item.unread,
                hostId = item.hostId,
                guestId = item.guestId,
                counterpart = CoffeeChatPartnerView(
                    accountId = counterpartId,
                    displayName = counterpart?.displayName ?: "탈퇴한 회원",
                    pictureUrl = counterpart?.pictureUrl,
                ),
                blog = CoffeeChatBlogView(
                    blogId = item.blogId,
                    slug = blog?.slug ?: "",
                    title = blog?.title?.takeIf { it.isNotBlank() } ?: blog?.slug?.let { "@$it" } ?: "삭제된 블로그",
                ),
                originPost = post?.let {
                    CoffeeChatPostView(
                        postId = it.postId,
                        slug = it.slug,
                        title = it.title,
                    )
                },
            )
        }
    }
}

data class MyCoffeeChatPageView(
    val items: List<MyCoffeeChatItemView>,
    val nextCursor: String?,
)

data class MyCoffeeChatItemView(
    val sessionId: UUID,
    val viewerRole: String,
    val status: String,
    val pricingType: String,
    val applicationMessage: String,
    val declineReason: String?,
    val closedBy: UUID?,
    val expiresAt: Instant,
    val acceptedAt: Instant?,
    val closedAt: Instant?,
    val hostLastReadAt: Instant?,
    val guestLastReadAt: Instant?,
    val lastMessageAt: Instant,
    val lastMessagePreview: String?,
    val createdAt: Instant,
    val unread: Boolean,
    val hostId: UUID,
    val guestId: UUID,
    val counterpart: CoffeeChatPartnerView,
    val blog: CoffeeChatBlogView,
    val originPost: CoffeeChatPostView?,
)

data class CoffeeChatPartnerView(
    val accountId: UUID,
    val displayName: String,
    val pictureUrl: String?,
)

data class CoffeeChatBlogView(
    val blogId: UUID,
    val slug: String,
    val title: String,
)

data class CoffeeChatPostView(
    val postId: UUID,
    val slug: String,
    val title: String,
)
