package com.contentria.notification.presentation.messaging

import com.contentria.coffeechat.api.event.CoffeeChatAccepted
import com.contentria.coffeechat.api.event.CoffeeChatDeclined
import com.contentria.coffeechat.api.event.CoffeeChatRequested
import com.contentria.coffeechat.api.event.CoffeeChatTopics
import com.contentria.notification.application.CoffeeChatNotifier
import com.contentria.platform.messaging.EventEnvelope
import com.contentria.platform.messaging.Inbox
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component

/**
 * 커피챗 세션 이벤트를 수신해 인앱 알림과 안내 이메일을 처리합니다.
 * 외부 메일 발송은 인박스 DB 트랜잭션이 커밋된 직후에만 수행해 DB 커넥션 점유를 방지합니다.
 */
@Component
class CoffeeChatSessionConsumer(
    @Qualifier(NotificationInbox.BEAN) private val inbox: Inbox,
    private val notifier: CoffeeChatNotifier,
) {

    @KafkaListener(topics = [CoffeeChatTopics.SESSION], groupId = CONSUMER)
    fun on(message: String) {
        val envelope = EventEnvelope.parse(message)
        when {
            envelope.type == CoffeeChatRequested.TYPE && envelope.version == CoffeeChatRequested.VERSION -> {
                val event = envelope.payloadAs<CoffeeChatRequested>()
                val first = inbox.processOnce(envelope.eventId, CONSUMER) {
                    notifier.recordRequested(
                        eventId = envelope.eventId,
                        sessionId = event.sessionId,
                        blogId = event.blogId,
                        hostId = event.hostId,
                        guestId = event.guestId,
                        originPostId = event.originPostId,
                    )
                }
                if (first) {
                    notifier.sendRequestedMail(
                        sessionId = event.sessionId,
                        blogId = event.blogId,
                        hostId = event.hostId,
                        guestId = event.guestId,
                        originPostId = event.originPostId,
                        applicationMessage = event.applicationMessage,
                    )
                }
            }
            envelope.type == CoffeeChatAccepted.TYPE && envelope.version == CoffeeChatAccepted.VERSION -> {
                val event = envelope.payloadAs<CoffeeChatAccepted>()
                val first = inbox.processOnce(envelope.eventId, CONSUMER) {
                    notifier.recordAccepted(
                        eventId = envelope.eventId,
                        sessionId = event.sessionId,
                        blogId = event.blogId,
                        hostId = event.hostId,
                        guestId = event.guestId,
                        originPostId = event.originPostId,
                    )
                }
                if (first) {
                    notifier.sendAcceptedMail(
                        sessionId = event.sessionId,
                        blogId = event.blogId,
                        hostId = event.hostId,
                        guestId = event.guestId,
                    )
                }
            }
            envelope.type == CoffeeChatDeclined.TYPE && envelope.version == CoffeeChatDeclined.VERSION -> {
                val event = envelope.payloadAs<CoffeeChatDeclined>()
                inbox.processOnce(envelope.eventId, CONSUMER) {
                    notifier.recordDeclined(
                        eventId = envelope.eventId,
                        sessionId = event.sessionId,
                        blogId = event.blogId,
                        hostId = event.hostId,
                        guestId = event.guestId,
                        originPostId = event.originPostId,
                    )
                }
            }
        }
    }

    companion object {
        const val CONSUMER = "notification.coffeechat-session"
    }
}
