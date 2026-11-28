package com.contentria.interaction.domain.comment

import com.contentria.interaction.domain.InteractionSchema
import com.contentria.shared.id.Ids
import com.contentria.shared.persistence.AuditableEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.LockModeType
import jakarta.persistence.NamedQuery
import jakarta.persistence.Table
import java.util.UUID

/**
 * 게시글에 작성된 댓글 또는 답글 애그리거트입니다 (docs/contexts/interaction/01-rules.md, 흐름 3과 4).
 *
 * 답글을 포함한 모든 댓글은 개별 애그리거트이며 부모 댓글은 ID로만 참조합니다.
 * 따라서 답글 존재 여부는 유스케이스에서 확인하여 완전 삭제와 [leavePlaceholder] 중 하나를 결정합니다 (02-implementation, 애그리거트 경계).
 */
@Entity
// 동일 최상위 댓글 하위 변경 시 답글 행을 먼저 잠근 뒤 부모 행을 잠가, 삭제 중인 댓글에 답글이 달리거나
// 동시에 삭제된 답글들이 부모 빈자리 정리를 놓치는 경쟁 상태를 방지합니다 (02-implementation, 동시성).
@NamedQuery(
    name = "Comment.findForUpdate",
    query = "select c from Comment c where c.id = ?1",
    lockMode = LockModeType.PESSIMISTIC_WRITE,
)
// 최상위 댓글을 오래된 순으로 커서 이후부터 페이지 크기(20개)보다 1개 더 조회해 다음 페이지 존재 여부를 판별합니다.
@NamedQuery(
    name = "Comment.findTopLevelOnPost",
    query = "select c from Comment c where c.postId = ?1 and c.parentId is null and " +
        "(c.createdAt > ?2 or (c.createdAt = ?2 and c.id > ?3)) order by c.createdAt, c.id limit 21",
)
// 삭제되어 자리만 남은 댓글은 개수 집계에서 제외합니다 (01-rules, 공개 범위).
@NamedQuery(
    name = "Comment.countByPosts",
    query = "select c.postId as id, count(c) as total from Comment c where c.postId in ?1 and c.removed = false group by c.postId",
)
@Table(name = "comments", schema = InteractionSchema.NAME)
class Comment private constructor(
    id: UUID,
    postId: UUID,
    blogId: UUID,
    commenterId: UUID,
    parentId: UUID?,
    body: String,
) : AuditableEntity() {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    @Column(name = "post_id", nullable = false, updatable = false)
    val postId: UUID = postId

    @Column(name = "blog_id", nullable = false, updatable = false)
    val blogId: UUID = blogId

    /** 댓글을 작성한 회원 ID입니다. */
    @Column(name = "commenter_id", nullable = false, updatable = false)
    val commenterId: UUID = commenterId

    /** 답글 대상인 부모 댓글 ID이며, 최상위 댓글이면 null입니다. */
    @Column(name = "parent_id", updatable = false)
    val parentId: UUID? = parentId

    /** 댓글 본문이며, 삭제되어 자리만 남은 경우 빈 문자열입니다. */
    @Column(name = "body", nullable = false, length = BODY_MAX_LENGTH)
    var body: String = validBody(body)
        protected set

    /** 댓글이 수정되었는지 여부입니다 (01-rules 흐름 4의 4번). */
    @Column(name = "edited", nullable = false)
    var edited: Boolean = false
        protected set

    /** 답글이 남아 있어 자리만 유지된 채 삭제 처리되었는지 여부입니다 (01-rules 흐름 4의 5번). */
    @Column(name = "removed", nullable = false)
    var removed: Boolean = false
        protected set

    val isReply: Boolean get() = parentId != null

    /** 부모 댓글과 동일한 게시글·블로그에 속하는 답글을 생성합니다 (흐름 3의 4, 5번). */
    fun reply(commenterId: UUID, body: String): Comment {
        if (isReply) throw CommentException.ReplyToReply()
        if (removed) throw CommentException.Removed()
        return Comment(Ids.newId(), postId, blogId, commenterId, parentId = id, body = body)
    }

    /** 작성자 본인이 삭제되지 않은 댓글의 본문을 수정합니다 (흐름 4의 1, 2, 4번). */
    fun edit(editorId: UUID, newBody: String) {
        requireChangeableBy(editorId)
        body = validBody(newBody)
        edited = true
    }

    /**
     * 본문을 비우고 삭제 표시만 남겨 하위 답글의 맥락을 유지합니다 (흐름 4의 5번).
     * 답글이 존재하는 최상위 댓글에 대해서만 유스케이스가 호출합니다.
     */
    fun leavePlaceholder(requesterId: UUID) {
        requireChangeableBy(requesterId)
        body = ""
        removed = true
    }

    /** 작성자 본인이며 아직 삭제되지 않은 댓글인지 검증합니다 (흐름 4의 1, 2번). */
    fun requireChangeableBy(accountId: UUID) {
        if (commenterId != accountId) throw CommentException.NotAuthor()
        if (removed) throw CommentException.Removed()
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is Comment && id == other.id)

    override fun hashCode(): Int = id.hashCode()

    companion object {

        const val BODY_MAX_LENGTH = 1000

        /** 최상위 댓글을 생성합니다. 답글은 [reply]를 통해 생성합니다. */
        fun write(postId: UUID, blogId: UUID, commenterId: UUID, body: String): Comment =
            Comment(Ids.newId(), postId, blogId, commenterId, parentId = null, body = body)

        /** 앞뒤 공백은 제거하고 본문 내부 줄바꿈은 유지한 뒤 길이를 검증합니다 (01-rules, 처음 정하는 값). */
        private fun validBody(raw: String): String {
            val body = raw.trim()
            if (body.length !in 1..BODY_MAX_LENGTH) throw CommentException.InvalidBody()
            return body
        }
    }
}
