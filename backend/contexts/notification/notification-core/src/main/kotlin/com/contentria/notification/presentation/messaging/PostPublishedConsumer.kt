package com.contentria.notification.presentation.messaging

import com.contentria.notification.application.NewPostNotifier
import com.contentria.platform.messaging.EventEnvelope
import com.contentria.platform.messaging.Inbox
import com.contentria.publishing.api.event.PostPublished
import com.contentria.publishing.api.event.PublishingTopics
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component

/**
 * 게시글 발행 이벤트를 수신해 블로그 구독자에게 새 글 알림을 생성합니다 (02-implementation, 이벤트).
 * 같은 토픽의 다른 이벤트나 알 수 없는 버전의 메시지는 무시합니다.
 */
@Component
class PostPublishedConsumer(
    @Qualifier(NotificationInbox.BEAN) private val inbox: Inbox,
    private val newPosts: NewPostNotifier,
) {

    @KafkaListener(topics = [PublishingTopics.POST], groupId = CONSUMER)
    fun on(message: String) {
        val envelope = EventEnvelope.parse(message)
        if (envelope.type != PostPublished.TYPE || envelope.version != PostPublished.VERSION) return
        val event = envelope.payloadAs<PostPublished>()
        // 인박스 트랜잭션을 열기 전에 interaction을 먼저 조회하며, 중복 수신된 이벤트는 인박스에서 걸러집니다.
        val subscribers = newPosts.subscribersOf(event.blogId)
        inbox.processOnce(envelope.eventId, CONSUMER) {
            newPosts.notify(envelope.eventId, event.postId, event.blogId, subscribers)
        }
    }

    companion object {
        /** Kafka 컨슈머 그룹 ID이자 인박스에 기록되는 소비자 식별자입니다. */
        const val CONSUMER = "notification.post-published"
    }
}
