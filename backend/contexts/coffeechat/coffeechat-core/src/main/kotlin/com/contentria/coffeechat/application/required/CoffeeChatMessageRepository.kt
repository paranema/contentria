package com.contentria.coffeechat.application.required

import com.contentria.coffeechat.domain.message.CoffeeChatMessage
import org.springframework.data.repository.Repository
import java.time.Instant
import java.util.UUID

interface CoffeeChatMessageRepository : Repository<CoffeeChatMessage, UUID> {
    fun save(message: CoffeeChatMessage): CoffeeChatMessage
    fun findPageForSession(sessionId: UUID, afterAt: Instant, afterId: UUID): List<CoffeeChatMessage>
}
