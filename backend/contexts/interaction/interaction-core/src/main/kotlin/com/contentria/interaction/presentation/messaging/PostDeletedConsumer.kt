package com.contentria.interaction.presentation.messaging

import com.contentria.interaction.application.PostCleanupService
import com.contentria.platform.messaging.EventEnvelope
import com.contentria.platform.messaging.Inbox
import com.contentria.publishing.api.event.PostDeleted
import com.contentria.publishing.api.event.PublishingTopics
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component

/**
 * 삭제된 게시글의 댓글과 좋아요를 정리하는 이벤트 소비자입니다 (02-implementation, 이벤트).
 * 같은 토픽의 다른 이벤트나 알 수 없는 버전의 메시지는 무시합니다.
 */
@Component
class PostDeletedConsumer(
    @Qualifier(InteractionInbox.BEAN) private val inbox: Inbox,
    private val cleanup: PostCleanupService,
) {

    @KafkaListener(topics = [PublishingTopics.POST], groupId = CONSUMER)
    fun on(message: String) {
        val envelope = EventEnvelope.parse(message)
        if (envelope.type != PostDeleted.TYPE || envelope.version != PostDeleted.VERSION) return
        inbox.processOnce(envelope.eventId, CONSUMER) {
            cleanup.removeAllFor(envelope.payloadAs<PostDeleted>().postId)
        }
    }

    companion object {
        /** Kafka 컨슈머 그룹 ID이자 인박스에 기록되는 소비자 식별자입니다. */
        const val CONSUMER = "interaction.post-deleted"
    }
}
