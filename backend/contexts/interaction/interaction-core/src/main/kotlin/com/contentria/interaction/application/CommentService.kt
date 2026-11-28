package com.contentria.interaction.application

import com.contentria.interaction.api.event.CommentAdded
import com.contentria.interaction.domain.comment.Comment
import com.contentria.interaction.domain.comment.CommentRepository
import com.contentria.interaction.infra.client.MemberClient
import com.contentria.interaction.infra.client.PublishingClient
import com.contentria.interaction.infra.messaging.OutboxCommentEvents
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.time.Instant
import java.util.UUID

/**
 * 댓글 조회·작성·수정·삭제 유스케이스를 처리합니다 (docs/contexts/interaction/01-rules.md, 흐름 3과 4).
 * 쓰기 트랜잭션을 열기 전에 member와 publishing 컨텍스트를 먼저 조회하며, 삭제 시에는 다른 컨텍스트를 조회하지 않습니다 (01-rules 전제 5).
 */
@Service
class CommentService(
    private val comments: CommentRepository,
    private val member: MemberClient,
    private val publishing: PublishingClient,
    private val events: OutboxCommentEvents,
    private val transactions: TransactionTemplate,
) {

    private val reads = TransactionTemplate(requireNotNull(transactions.transactionManager)).apply { isReadOnly = true }

    /** 게시글의 최상위 댓글을 오래된 순으로 조회하며, 각 댓글의 답글 목록을 함께 묶어 반환합니다. */
    fun comments(postId: UUID, cursor: String?): CommentPage {
        publishing.publicPost(postId) ?: throw InteractionException.PostNotFound()
        val after = CommentCursor.decode(cursor)
        return reads.execute {
            val rows = comments.findTopLevelOnPost(postId, after.at, after.id)
            val shown = rows.take(CommentPage.SIZE)
            val replies = if (shown.isEmpty()) emptyMap() else comments.findByParentIdInOrderByCreatedAtAscIdAsc(shown.map { it.id }).groupBy { it.parentId }
            val next = if (rows.size > CommentPage.SIZE) shown.last().let { CommentCursor(it.createdAt, it.id).encode() } else null
            CommentPage(shown.map { CommentView.of(it, replies[it.id].orEmpty()) }, next)
        }!!
    }

    /** 댓글을 작성합니다 (흐름 3). [parentId]가 주어지면 답글로 작성합니다. */
    fun write(accountId: UUID, postId: UUID, body: String, parentId: UUID?): CommentView {
        if (!member.canInteract(accountId)) throw InteractionException.NotAllowed()
        val post = publishing.publicPost(postId) ?: throw InteractionException.PostNotFound()

        return transactions.execute {
            val parent = parentId?.let { id ->
                comments.findForUpdate(id)?.takeIf { it.postId == postId } ?: throw InteractionException.InvalidParent()
            }
            val comment = comments.save(parent?.reply(accountId, body) ?: Comment.write(postId, post.blogId, accountId, body))
            events.added(CommentAdded(comment.id, postId, post.blogId, post.ownerId, accountId, parent?.commenterId, comment.createdAt))
            CommentView.of(comment)
        }!!
    }

    /** 댓글 본문을 수정합니다 (흐름 4의 1~4번). */
    fun edit(accountId: UUID, commentId: UUID, body: String): CommentView {
        if (!member.canInteract(accountId)) throw InteractionException.NotAllowed()
        val postId = comments.findById(commentId)?.postId ?: throw InteractionException.CommentNotFound()
        publishing.publicPost(postId) ?: throw InteractionException.PostNotFound()

        return transactions.execute {
            val comment = comments.findForUpdate(commentId) ?: throw InteractionException.CommentNotFound()
            comment.edit(accountId, body)
            CommentView.of(comment)
        }!!
    }

    /**
     * 댓글을 삭제합니다 (흐름 4의 5, 6번). 답글이 달린 최상위 댓글은 자리만 남기고, 그 외에는 바로 삭제합니다.
     * 자리만 남은 부모 댓글의 마지막 답글이 삭제되면 한 트랜잭션 안에서 부모 자리도 함께 정리합니다 (02-implementation, 애그리거트 경계).
     */
    fun delete(accountId: UUID, commentId: UUID) {
        transactions.executeWithoutResult {
            val comment = comments.findForUpdate(commentId) ?: throw InteractionException.CommentNotFound()
            comment.requireChangeableBy(accountId)
            val parentId = comment.parentId
            if (parentId == null) {
                if (comments.existsByParentId(comment.id)) comment.leavePlaceholder(accountId) else comments.delete(comment)
                return@executeWithoutResult
            }
            val parent = comments.findForUpdate(parentId)
            comments.delete(comment)
            if (parent != null && parent.removed && !comments.existsByParentId(parentId)) comments.delete(parent)
        }
    }
}

data class CommentPage(val comments: List<CommentView>, val nextCursor: String?) {
    companion object {
        /** 한 페이지당 조회할 최상위 댓글 수이며, 각 댓글의 답글은 모두 함께 포함됩니다. */
        const val SIZE = 20
    }
}

/** 독자에게 노출되는 댓글 응답 모델입니다. 삭제되어 자리만 남은 댓글은 본문과 작성자를 노출하지 않습니다. */
data class CommentView(
    val commentId: UUID,
    val parentId: UUID?,
    val commenterId: UUID?,
    val body: String,
    val edited: Boolean,
    val removed: Boolean,
    val createdAt: Instant,
    val replies: List<CommentView>,
) {
    companion object {
        fun of(comment: Comment, replies: List<Comment> = emptyList()): CommentView = CommentView(
            commentId = comment.id,
            parentId = comment.parentId,
            commenterId = comment.commenterId.takeUnless { comment.removed },
            body = comment.body,
            edited = comment.edited,
            removed = comment.removed,
            createdAt = comment.createdAt,
            replies = replies.map { of(it) },
        )
    }
}
