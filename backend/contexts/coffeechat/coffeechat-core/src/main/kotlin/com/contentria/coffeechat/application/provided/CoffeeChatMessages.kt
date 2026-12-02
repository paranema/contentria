package com.contentria.coffeechat.application.provided

import com.contentria.coffeechat.domain.message.CoffeeChatMessage
import com.contentria.coffeechat.domain.message.CoffeeChatMessageKind
import java.time.Instant
import java.util.UUID

interface GetCoffeeChatMessagesQuery {
    fun page(accountId: UUID, sessionId: UUID, cursor: String?): CoffeeChatMessagePage
}

interface SendCoffeeChatMessageUseCase {
    fun send(accountId: UUID, sessionId: UUID, body: String): CoffeeChatMessageView
}

data class CoffeeChatMessagePage(
    val messages: List<CoffeeChatMessageView>,
    val nextCursor: String?,
) {
    companion object {
        const val SIZE = 30
    }
}

data class CoffeeChatMessageView(
    val messageId: UUID,
    val sessionId: UUID,
    val senderId: UUID,
    val kind: CoffeeChatMessageKind,
    val body: String,
    val createdAt: Instant,
) {
    companion object {
        fun of(message: CoffeeChatMessage) = CoffeeChatMessageView(
            messageId = message.id,
            sessionId = message.sessionId,
            senderId = message.senderId,
            kind = message.kind,
            body = message.body,
            createdAt = message.createdAt,
        )
    }
}
