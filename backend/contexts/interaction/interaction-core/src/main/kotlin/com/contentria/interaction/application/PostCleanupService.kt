package com.contentria.interaction.application

import com.contentria.interaction.domain.comment.CommentRepository
import com.contentria.interaction.domain.like.LikeRepository
import com.contentria.interaction.domain.subscription.SubscriptionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * 삭제된 게시글·블로그에 속한 구독, 댓글, 좋아요를 정리합니다 (01-rules, 다른 컨텍스트의 일로 생기는 것).
 * 삭제 이벤트 수신 후 인박스 기록과 같은 트랜잭션 안에서 관련 애그리거트를 일괄 삭제합니다 (02-implementation, 애그리거트 경계).
 */
@Service
class PostCleanupService(
    private val subscriptions: SubscriptionRepository,
    private val comments: CommentRepository,
    private val likes: LikeRepository,
) {

    @Transactional
    fun removeAllFor(postId: UUID) {
        comments.deleteByPostId(postId)
        likes.deleteByPostId(postId)
    }

    @Transactional
    fun removeAllForBlog(blogId: UUID, postIds: Collection<UUID>) {
        subscriptions.deleteByBlogId(blogId)
        if (postIds.isNotEmpty()) {
            comments.deleteByPostIdIn(postIds)
            likes.deleteByPostIdIn(postIds)
        }
    }
}
