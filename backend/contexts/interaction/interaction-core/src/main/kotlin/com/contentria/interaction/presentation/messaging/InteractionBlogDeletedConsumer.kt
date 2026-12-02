package com.contentria.interaction.presentation.messaging

import com.contentria.interaction.application.PostCleanupService
import com.contentria.platform.messaging.EventEnvelope
import com.contentria.platform.messaging.Inbox
import com.contentria.publishing.api.event.BlogDeleted
import com.contentria.publishing.api.event.PublishingTopics
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component

/**
 * 삭제된 블로그의 구독과 하위 게시글의 댓글·좋아요를 일괄 정리하는 이벤트 소비자입니다.
 */
@Component
class InteractionBlogDeletedConsumer(
    @Qualifier(InteractionInbox.BEAN) private val inbox: Inbox,
    private val cleanup: PostCleanupService,
) {

    @KafkaListener(topics = [PublishingTopics.BLOG], groupId = CONSUMER)
    fun on(message: String) {
        val envelope = EventEnvelope.parse(message)
        if (envelope.type != BlogDeleted.TYPE || envelope.version != BlogDeleted.VERSION) return
        val event = envelope.payloadAs<BlogDeleted>()
        inbox.processOnce(envelope.eventId, CONSUMER) {
            cleanup.removeAllForBlog(event.blogId, event.postIds)
        }
    }

    companion object {
        const val CONSUMER = "interaction.blog-deleted"
    }
}
