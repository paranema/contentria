package com.contentria.interaction.application

import com.contentria.interaction.api.GetInteractionCountsQuery
import com.contentria.interaction.domain.comment.CommentRepository
import com.contentria.interaction.domain.like.LikeRepository
import com.contentria.interaction.domain.subscription.SubscriptionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * 화면과 다른 컨텍스트에 좋아요·댓글·구독자 수를 제공합니다.
 * 읽기 전용 트랜잭션에서 인덱스 컬럼 기반의 그룹 집계 쿼리를 수행합니다.
 */
@Service
class InteractionCountService(
    private val likes: LikeRepository,
    private val comments: CommentRepository,
    private val subscriptions: SubscriptionRepository,
) : GetInteractionCountsQuery {

    @Transactional(readOnly = true)
    override fun likeCounts(postIds: Set<UUID>): Map<UUID, Long> =
        withZeros(postIds) { likes.countByPosts(it).associate { row -> row.id to row.total } }

    @Transactional(readOnly = true)
    override fun commentCounts(postIds: Set<UUID>): Map<UUID, Long> =
        withZeros(postIds) { comments.countByPosts(it).associate { row -> row.id to row.total } }

    @Transactional(readOnly = true)
    override fun subscriberCounts(blogIds: Set<UUID>): Map<UUID, Long> =
        withZeros(blogIds) { subscriptions.countByBlogs(it).associate { row -> row.id to row.total } }

    private fun withZeros(ids: Set<UUID>, counted: (Set<UUID>) -> Map<UUID, Long>): Map<UUID, Long> {
        if (ids.isEmpty()) return emptyMap()
        val found = counted(ids)
        return ids.associateWith { found[it] ?: 0L }
    }
}
