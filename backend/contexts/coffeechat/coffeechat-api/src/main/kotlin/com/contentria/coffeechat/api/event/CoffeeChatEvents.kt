package com.contentria.coffeechat.api.event

import java.time.Instant
import java.util.UUID

/** 커피챗 컨텍스트가 발행하는 Kafka 토픽 상수입니다. */
object CoffeeChatTopics {
    const val SESSION = "coffeechat.session"
}

/** 독자가 블로그에 새 커피챗을 신청했을 때 발행되는 이벤트입니다. */
data class CoffeeChatRequested(
    val sessionId: UUID,
    val blogId: UUID,
    val hostId: UUID,
    val guestId: UUID,
    val originPostId: UUID?,
    val applicationMessage: String,
    val requestedAt: Instant,
) {
    companion object {
        const val TYPE = "CoffeeChatRequested"
        const val VERSION = 1
    }
}

/** 블로거(호스트)가 커피챗 신청을 수락했을 때 발행되는 이벤트입니다. */
data class CoffeeChatAccepted(
    val sessionId: UUID,
    val blogId: UUID,
    val hostId: UUID,
    val guestId: UUID,
    val originPostId: UUID?,
    val acceptedAt: Instant,
) {
    companion object {
        const val TYPE = "CoffeeChatAccepted"
        const val VERSION = 1
    }
}

/** 블로거(호스트)가 커피챗 신청을 거절했을 때 발행되는 이벤트입니다. */
data class CoffeeChatDeclined(
    val sessionId: UUID,
    val blogId: UUID,
    val hostId: UUID,
    val guestId: UUID,
    val originPostId: UUID?,
    val declineReason: String?,
    val declinedAt: Instant,
) {
    companion object {
        const val TYPE = "CoffeeChatDeclined"
        const val VERSION = 1
    }
}
