package com.contentria.notification.application

import com.contentria.notification.domain.notification.Notification
import com.contentria.notification.domain.notification.NotificationKind
import com.contentria.notification.domain.push.PushTokenRepository
import com.contentria.notification.infra.push.ExpoPushClient
import com.contentria.notification.infra.push.ExpoPushMessage
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager

/**
 * 저장된 인앱 알림에 대응하는 Expo 푸시 알림을 트랜잭션 커밋 이후 발송하고,
 * 만료(`DeviceNotRegistered`) 응답을 받은 토큰을 정리합니다.
 */
@Service
class PushNotificationService(
    private val pushTokens: PushTokenRepository,
    private val expoPushClient: ExpoPushClient,
) {

    private val log = LoggerFactory.getLogger(javaClass)

    fun scheduleFor(notifications: List<Notification>) {
        if (notifications.isEmpty()) return
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                object : TransactionSynchronization {
                    override fun afterCommit() {
                        sendSafely(notifications)
                    }
                },
            )
        } else {
            sendSafely(notifications)
        }
    }

    fun sendFor(notifications: List<Notification>) {
        if (notifications.isEmpty()) return
        val recipientIds = notifications.map { it.recipientId }.distinct()
        val tokensByAccount = pushTokens.findAllByAccountIdIn(recipientIds).groupBy { it.accountId }
        if (tokensByAccount.isEmpty()) return

        val messages = notifications.flatMap { notification ->
            val targets = tokensByAccount[notification.recipientId].orEmpty()
            val copy = messageCopyFor(notification.kind)
            val data = buildMap {
                put("kind", notification.kind.name)
                put("blogId", notification.blogId.toString())
                notification.postId?.let { put("postId", it.toString()) }
                notification.coffeeChatId?.let { put("coffeeChatId", it.toString()) }
            }
            targets.map { token ->
                ExpoPushMessage(
                    to = token.token,
                    title = copy.first,
                    body = copy.second,
                    data = data,
                )
            }
        }

        val staleTokens = expoPushClient.send(messages)
        if (staleTokens.isNotEmpty()) {
            runCatching { pushTokens.deleteAllByTokenIn(staleTokens) }
                .onFailure { e -> log.warn("Failed to delete {} stale push tokens: {}", staleTokens.size, e.message) }
        }
    }

    private fun sendSafely(notifications: List<Notification>) {
        runCatching { sendFor(notifications) }
            .onFailure { e -> log.warn("Push notification dispatch failed: {}", e.message) }
    }

    private fun messageCopyFor(kind: NotificationKind): Pair<String, String> = when (kind) {
        NotificationKind.NEW_POST -> "새 글이 발행되었습니다" to "구독 중인 블로그에 새 글이 올라왔습니다."
        NotificationKind.COMMENT_ON_POST -> "새 댓글" to "회원님의 게시글에 새 댓글이 달렸습니다."
        NotificationKind.REPLY_TO_COMMENT -> "새 답글" to "회원님의 댓글에 새 답글이 달렸습니다."
        NotificationKind.COFFEE_CHAT_REQUESTED -> "커피챗 신청" to "새로운 커피챗 신청이 도착했습니다."
        NotificationKind.COFFEE_CHAT_ACCEPTED -> "커피챗 수락" to "커피챗 신청이 수락되었습니다. 대화를 시작해보세요."
        NotificationKind.COFFEE_CHAT_DECLINED -> "커피챗 안내" to "커피챗 신청이 거절되었습니다."
    }
}
