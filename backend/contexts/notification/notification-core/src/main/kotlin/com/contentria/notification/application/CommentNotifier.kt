package com.contentria.notification.application

import com.contentria.notification.domain.notification.CommentRecipients
import com.contentria.notification.domain.notification.Notification
import com.contentria.notification.infra.persistence.NotificationWriter
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

/** 댓글·답글 이벤트에 포함된 정보만으로 알림 대상을 계산해 알림을 생성합니다 (docs/contexts/notification/01-rules.md, 흐름 2). */
@Service
class CommentNotifier(
    private val writer: NotificationWriter,
    private val pushNotifications: PushNotificationService,
    private val clock: Clock,
) {

    @Transactional
    fun notify(
        eventId: UUID,
        commentId: UUID,
        postId: UUID,
        blogId: UUID,
        blogOwnerId: UUID,
        commenterId: UUID,
        parentCommenterId: UUID?,
    ) {
        val at = clock.instant()
        val notifications = CommentRecipients.of(commenterId, blogOwnerId, parentCommenterId).map { recipient ->
            Notification.aboutComment(recipient, postId, blogId, commentId, commenterId, eventId, at)
        }
        writer.insertAll(notifications)
        pushNotifications.scheduleFor(notifications)
    }
}
