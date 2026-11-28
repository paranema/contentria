package com.contentria.notification.domain.notification

import com.contentria.notification.domain.NotificationSchema
import com.contentria.shared.id.Ids
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.NamedQuery
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.time.Instant
import java.util.UUID

/**
 * 다른 컨텍스트에서 일어난 일을 회원별로 기록하는 알림 애그리거트입니다 (docs/contexts/notification/01-rules.md).
 * 각 알림은 수신자별로 독립된 애그리거트입니다.
 *
 * 제목과 작성자 이름은 화면에서 조합하도록 ID만 저장하므로, 변경된 제목·이름이 최신 상태로 보이며 비공개 전환된 글은 자연스럽게 제외됩니다 (01-rules, 왜).
 */
@Entity
// 수신자의 알림을 최신순으로 커서 이후부터 페이지 크기(20개)보다 1개 더 조회해 다음 페이지 존재 여부를 판별합니다.
@NamedQuery(
    name = "Notification.findPageFor",
    query = "select n from Notification n where n.recipientId = ?1 and " +
        "(n.createdAt < ?2 or (n.createdAt = ?2 and n.id < ?3)) order by n.createdAt desc, n.id desc limit 21",
)
@Table(
    name = "notifications",
    schema = NotificationSchema.NAME,
    uniqueConstraints = [UniqueConstraint(name = "uq_notifications_event_recipient", columnNames = ["source_event_id", "recipient_id"])],
)
class Notification private constructor(
    id: UUID,
    recipientId: UUID,
    kind: NotificationKind,
    postId: UUID,
    blogId: UUID,
    commentId: UUID?,
    actorId: UUID?,
    sourceEventId: UUID,
    createdAt: Instant,
) {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    @Column(name = "recipient_id", nullable = false, updatable = false)
    val recipientId: UUID = recipientId

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, updatable = false, length = 30)
    val kind: NotificationKind = kind

    @Column(name = "post_id", nullable = false, updatable = false)
    val postId: UUID = postId

    @Column(name = "blog_id", nullable = false, updatable = false)
    val blogId: UUID = blogId

    /** 대상 댓글 또는 답글 ID이며, 새 글 알림이면 null입니다. */
    @Column(name = "comment_id", updatable = false)
    val commentId: UUID? = commentId

    /** 댓글 또는 답글 작성자 ID이며, 블로그 정보로 작성자를 알 수 있는 새 글 알림이면 null입니다. */
    @Column(name = "actor_id", updatable = false)
    val actorId: UUID? = actorId

    /** 알림을 발생시킨 원본 이벤트 ID로, 이벤트와 수신자 조합당 하나의 알림만 허용합니다. */
    @Column(name = "source_event_id", nullable = false, updatable = false)
    val sourceEventId: UUID = sourceEventId

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = createdAt

    @Column(name = "read_at")
    var readAt: Instant? = null
        protected set

    val isRead: Boolean get() = readAt != null

    /** 알림을 읽음 처리하며, 이미 읽은 알림이면 최초 읽은 시각을 유지합니다 (흐름 3의 4, 5번). */
    fun markRead(at: Instant) {
        if (readAt == null) readAt = at
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is Notification && id == other.id)

    override fun hashCode(): Int = id.hashCode()

    companion object {

        /** 블로그의 각 구독자에게 전달할 새 글 알림을 생성합니다 (흐름 1). */
        fun newPost(recipientId: UUID, postId: UUID, blogId: UUID, sourceEventId: UUID, at: Instant) =
            Notification(Ids.newId(), recipientId, NotificationKind.NEW_POST, postId, blogId, null, null, sourceEventId, at)

        /** [CommentRecipients]가 결정한 각 수신자에게 전달할 댓글·답글 알림을 생성합니다 (흐름 2). */
        fun aboutComment(
            recipient: CommentRecipient,
            postId: UUID,
            blogId: UUID,
            commentId: UUID,
            actorId: UUID,
            sourceEventId: UUID,
            at: Instant,
        ) = Notification(Ids.newId(), recipient.accountId, recipient.kind, postId, blogId, commentId, actorId, sourceEventId, at)
    }
}
