package com.contentria.interaction.application

import com.contentria.interaction.domain.comment.CommentRepository
import com.contentria.interaction.domain.like.LikeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * 삭제된 게시글에 속한 댓글과 좋아요를 정리합니다 (01-rules, 다른 컨텍스트의 일로 생기는 것).
 * 게시글 삭제 이후 인박스 기록과 같은 트랜잭션 안에서 관련 애그리거트를 일괄 삭제합니다 (02-implementation, 애그리거트 경계).
 */
@Service
class PostCleanupService(
    private val comments: CommentRepository,
    private val likes: LikeRepository,
) {

    @Transactional
    fun removeAllFor(postId: UUID) {
        comments.deleteByPostId(postId)
        likes.deleteByPostId(postId)
    }
}
