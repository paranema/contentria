package com.contentria.notification.domain.notification

import java.util.UUID

/** 댓글 이벤트로 알림을 받을 수신자와 알림 종류를 나타냅니다. */
data class CommentRecipient(val accountId: UUID, val kind: NotificationKind) {
    init {
        require(kind != NotificationKind.NEW_POST) { "A comment does not make a new-post notification" }
    }
}

/**
 * 댓글 이벤트 정보만으로 알림 수신자와 종류를 결정합니다 (docs/contexts/notification/01-rules.md, 흐름 2).
 * 본인이 남긴 댓글에는 알림을 보내지 않으며 한 댓글로 같은 사람에게 중복 알림을 보내지 않습니다.
 * 부모 댓글 작성자를 먼저 판별하므로, 블로그 소유자의 댓글에 답글이 달리면 답글 알림 하나만 받습니다.
 */
object CommentRecipients {

    fun of(commenterId: UUID, blogOwnerId: UUID, parentCommenterId: UUID?): List<CommentRecipient> {
        val recipients = mutableListOf<CommentRecipient>()
        if (parentCommenterId != null && parentCommenterId != commenterId) {
            recipients += CommentRecipient(parentCommenterId, NotificationKind.REPLY_TO_COMMENT)
        }
        if (blogOwnerId != commenterId && recipients.none { it.accountId == blogOwnerId }) {
            recipients += CommentRecipient(blogOwnerId, NotificationKind.COMMENT_ON_POST)
        }
        return recipients
    }
}
