package com.contentria.interaction.api.event

import java.time.Instant
import java.util.UUID

/** 토픽 이름은 `<context>.<aggregate>` 규칙을 따릅니다 (docs/architecture/03-context-integration.md, 토픽). */
object InteractionTopics {
    const val COMMENT = "interaction.comment"
}

/**
 * 댓글 또는 답글이 작성되었음을 나타내는 이벤트입니다 (docs/contexts/interaction/02-implementation.md, 이벤트).
 * notification 컨텍스트가 interaction이나 publishing을 역조회하지 않도록 블로그 소유자와 부모 댓글 작성자 ID를 함께 담습니다.
 */
data class CommentAdded(
    val commentId: UUID,
    val postId: UUID,
    val blogId: UUID,
    val blogOwnerId: UUID,
    val commenterId: UUID,
    /** 답글 대상인 부모 댓글의 작성자 ID이며, 최상위 댓글이면 null입니다. */
    val parentCommenterId: UUID?,
    val addedAt: Instant,
) {
    companion object {
        const val TYPE = "CommentAdded"
        const val VERSION = 1
    }
}
