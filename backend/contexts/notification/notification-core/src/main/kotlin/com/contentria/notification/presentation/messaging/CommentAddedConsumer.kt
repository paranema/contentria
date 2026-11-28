package com.contentria.notification.presentation.messaging

import com.contentria.interaction.api.event.CommentAdded
import com.contentria.interaction.api.event.InteractionTopics
import com.contentria.notification.application.CommentNotifier
import com.contentria.platform.messaging.EventEnvelope
import com.contentria.platform.messaging.Inbox
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component

/** 댓글 작성 이벤트를 수신해 블로그 소유자와 부모 댓글 작성자에게 알림을 생성합니다 (02-implementation, 이벤트). */
@Component
class CommentAddedConsumer(
    @Qualifier(NotificationInbox.BEAN) private val inbox: Inbox,
    private val comments: CommentNotifier,
) {

    @KafkaListener(topics = [InteractionTopics.COMMENT], groupId = CONSUMER)
    fun on(message: String) {
        val envelope = EventEnvelope.parse(message)
        if (envelope.type != CommentAdded.TYPE || envelope.version != CommentAdded.VERSION) return
        val event = envelope.payloadAs<CommentAdded>()
        inbox.processOnce(envelope.eventId, CONSUMER) {
            comments.notify(
                eventId = envelope.eventId,
                commentId = event.commentId,
                postId = event.postId,
                blogId = event.blogId,
                blogOwnerId = event.blogOwnerId,
                commenterId = event.commenterId,
                parentCommenterId = event.parentCommenterId,
            )
        }
    }

    companion object {
        /** Kafka 컨슈머 그룹 ID이자 인박스에 기록되는 소비자 식별자입니다. */
        const val CONSUMER = "notification.comment-added"
    }
}
