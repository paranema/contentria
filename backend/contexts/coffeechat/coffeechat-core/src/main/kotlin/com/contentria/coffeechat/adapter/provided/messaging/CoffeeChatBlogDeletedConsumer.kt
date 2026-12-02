package com.contentria.coffeechat.adapter.provided.messaging

import com.contentria.coffeechat.application.provided.CanceledCoffeeChatNotice
import com.contentria.coffeechat.application.provided.CleanUpDeletedBlogCoffeeChatUseCase
import com.contentria.platform.messaging.EventEnvelope
import com.contentria.platform.messaging.Inbox
import com.contentria.publishing.api.event.BlogDeleted
import com.contentria.publishing.api.event.PublishingTopics
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component

/**
 * 삭제된 블로그의 커피챗 설정 행을 지우고 대기(`PENDING`) 세션을 일괄 취소하는 이벤트 소비자입니다.
 * 종료 이력(`COMPLETED`, `DECLINED`, `CANCELED`, `EXPIRED`)과 대화 메시지는 참여자의 읽기 전용 아카이브로 보존합니다.
 */
@Component
class CoffeeChatBlogDeletedConsumer(
    @Qualifier(CoffeeChatInbox.BEAN) private val inbox: Inbox,
    private val cleanup: CleanUpDeletedBlogCoffeeChatUseCase,
) {

    @KafkaListener(topics = [PublishingTopics.BLOG], groupId = CONSUMER)
    fun on(message: String) {
        val envelope = EventEnvelope.parse(message)
        if (envelope.type != BlogDeleted.TYPE || envelope.version != BlogDeleted.VERSION) return
        var notices: List<CanceledCoffeeChatNotice> = emptyList()
        val first = inbox.processOnce(envelope.eventId, CONSUMER) {
            notices = cleanup.cleanUpDeletedBlog(envelope.payloadAs<BlogDeleted>().blogId)
        }
        if (first && notices.isNotEmpty()) {
            cleanup.notifyBlogDeleted(notices)
        }
    }

    companion object {
        const val CONSUMER = "coffeechat.blog-deleted"
    }
}
