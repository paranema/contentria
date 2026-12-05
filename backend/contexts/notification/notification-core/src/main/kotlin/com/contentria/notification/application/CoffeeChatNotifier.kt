package com.contentria.notification.application

import com.contentria.notification.domain.notification.Notification
import com.contentria.notification.domain.notification.NotificationKind
import com.contentria.notification.infra.client.CoffeeChatMailClient
import com.contentria.notification.infra.persistence.NotificationWriter
import org.springframework.stereotype.Service
import java.time.Clock
import java.util.UUID

/** 커피챗 신청·수락·거절 이벤트에 대한 인앱 알림 적재와 이메일 발송을 조율합니다. */
@Service
class CoffeeChatNotifier(
    private val writer: NotificationWriter,
    private val mailClient: CoffeeChatMailClient,
    private val pushNotifications: PushNotificationService,
    private val clock: Clock,
) {

    fun recordRequested(
        eventId: UUID,
        sessionId: UUID,
        blogId: UUID,
        hostId: UUID,
        guestId: UUID,
        originPostId: UUID?,
    ) {
        val notifications = listOf(
            Notification.aboutCoffeeChat(
                recipientId = hostId,
                kind = NotificationKind.COFFEE_CHAT_REQUESTED,
                coffeeChatId = sessionId,
                blogId = blogId,
                postId = originPostId,
                actorId = guestId,
                sourceEventId = eventId,
                at = clock.instant(),
            ),
        )
        writer.insertAll(notifications)
        pushNotifications.scheduleFor(notifications)
    }

    fun sendRequestedMail(
        sessionId: UUID,
        blogId: UUID,
        hostId: UUID,
        guestId: UUID,
        originPostId: UUID?,
        applicationMessage: String,
    ) {
        mailClient.sendRequestedMail(sessionId, blogId, hostId, guestId, originPostId, applicationMessage)
    }

    fun recordAccepted(
        eventId: UUID,
        sessionId: UUID,
        blogId: UUID,
        hostId: UUID,
        guestId: UUID,
        originPostId: UUID?,
    ) {
        val notifications = listOf(
            Notification.aboutCoffeeChat(
                recipientId = guestId,
                kind = NotificationKind.COFFEE_CHAT_ACCEPTED,
                coffeeChatId = sessionId,
                blogId = blogId,
                postId = originPostId,
                actorId = hostId,
                sourceEventId = eventId,
                at = clock.instant(),
            ),
        )
        writer.insertAll(notifications)
        pushNotifications.scheduleFor(notifications)
    }

    fun sendAcceptedMail(sessionId: UUID, blogId: UUID, hostId: UUID, guestId: UUID) {
        mailClient.sendAcceptedMail(sessionId, blogId, hostId, guestId)
    }

    fun recordDeclined(
        eventId: UUID,
        sessionId: UUID,
        blogId: UUID,
        hostId: UUID,
        guestId: UUID,
        originPostId: UUID?,
    ) {
        val notifications = listOf(
            Notification.aboutCoffeeChat(
                recipientId = guestId,
                kind = NotificationKind.COFFEE_CHAT_DECLINED,
                coffeeChatId = sessionId,
                blogId = blogId,
                postId = originPostId,
                actorId = hostId,
                sourceEventId = eventId,
                at = clock.instant(),
            ),
        )
        writer.insertAll(notifications)
        pushNotifications.scheduleFor(notifications)
    }
}
