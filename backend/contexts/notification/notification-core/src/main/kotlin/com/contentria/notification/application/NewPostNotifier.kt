package com.contentria.notification.application

import com.contentria.notification.domain.notification.Notification
import com.contentria.notification.infra.client.InteractionClient
import com.contentria.notification.infra.persistence.NotificationWriter
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

/**
 * 새 글 발행 알림을 생성합니다 (docs/contexts/notification/01-rules.md, 흐름 1).
 * 쓰기 트랜잭션 밖에서 [subscribersOf]로 interaction을 먼저 조회한 뒤, 인박스 트랜잭션 안에서 [notify]를 실행합니다.
 */
@Service
class NewPostNotifier(
    private val interaction: InteractionClient,
    private val writer: NotificationWriter,
    private val pushNotifications: PushNotificationService,
    private val clock: Clock,
) {

    /** 현재 시점의 블로그 구독자 목록을 interaction 컨텍스트에서 조회하므로 트랜잭션 밖에서 호출합니다. */
    fun subscribersOf(blogId: UUID): List<UUID> = interaction.subscribersOf(blogId)

    /** 주어진 [subscribers] 각각에게 새 글 알림을 생성하며, 구독자가 없으면 아무것도 기록하지 않습니다 (흐름 1의 1번). */
    @Transactional
    fun notify(eventId: UUID, postId: UUID, blogId: UUID, subscribers: List<UUID>) {
        val at = clock.instant()
        val notifications = subscribers.map { Notification.newPost(it, postId, blogId, eventId, at) }
        writer.insertAll(notifications)
        pushNotifications.scheduleFor(notifications)
    }
}
