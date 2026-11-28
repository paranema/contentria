package com.contentria.interaction.application

import com.contentria.interaction.domain.subscription.Subscription
import com.contentria.interaction.domain.subscription.SubscriptionRepository
import com.contentria.interaction.infra.client.MemberClient
import com.contentria.interaction.infra.client.PublishingClient
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import java.time.Instant
import java.util.UUID

/**
 * 블로그 구독과 구독 취소를 처리합니다 (docs/contexts/interaction/01-rules.md, 흐름 1).
 * 구독과 취소는 목표 상태를 선언하므로 중복 요청도 성공으로 처리하며 (01-rules, 같은 요청을 다시 보내도 결과가 같다),
 * 트랜잭션을 열기 전에 member와 publishing 컨텍스트를 먼저 조회합니다.
 */
@Service
class SubscriptionService(
    private val subscriptions: SubscriptionRepository,
    private val member: MemberClient,
    private val publishing: PublishingClient,
    private val transactions: TransactionTemplate,
) {

    fun subscribe(accountId: UUID, blogSlug: String) {
        if (!member.canInteract(accountId)) throw InteractionException.NotAllowed()
        val blog = publishing.blogBySlug(blogSlug) ?: throw InteractionException.BlogNotFound()
        if (blog.ownerId == accountId) throw InteractionException.OwnBlog()

        try {
            transactions.executeWithoutResult {
                if (!subscriptions.existsBySubscriberIdAndBlogId(accountId, blog.blogId)) {
                    subscriptions.save(Subscription.of(accountId, blog.blogId))
                }
            }
        } catch (e: DataIntegrityViolationException) {
            // 동시 요청으로 유니크 제약에 걸린 경우 이미 구독된 상태이므로 정상 처리합니다.
        }
    }

    /** 계정이나 블로그 상태와 무관하게 구독을 취소하며, 존재하지 않는 블로그면 아무 작업도 하지 않습니다 (01-rules 전제 5). */
    fun unsubscribe(accountId: UUID, blogSlug: String) {
        val blog = publishing.blogBySlug(blogSlug) ?: return
        transactions.executeWithoutResult { subscriptions.deleteBySubscriberIdAndBlogId(accountId, blog.blogId) }
    }

    /** 계정이 구독 중인 블로그 목록을 최근 구독순으로 현재 슬러그와 함께 반환합니다. */
    fun subscribedBlogs(accountId: UUID): List<SubscribedBlog> {
        val mine = transactions.execute { subscriptions.findBySubscriberIdOrderByCreatedAtDesc(accountId) }!!
        val blogs = publishing.blogs(mine.map { it.blogId }.toSet())
        return mine.mapNotNull { subscription ->
            blogs[subscription.blogId]?.let { SubscribedBlog(subscription.blogId, it.slug, subscription.createdAt) }
        }
    }

    @Transactional(readOnly = true)
    fun isSubscribed(accountId: UUID, blogSlug: String): Boolean {
        val blog = publishing.blogBySlug(blogSlug) ?: return false
        return subscriptions.existsBySubscriberIdAndBlogId(accountId, blog.blogId)
    }
}

data class SubscribedBlog(val blogId: UUID, val slug: String, val subscribedAt: Instant)
