package com.contentria.coffeechat.application.provided

import com.contentria.coffeechat.api.CoffeeChatSessionSummary
import java.util.UUID

interface RequestCoffeeChatUseCase {
    fun request(command: RequestCoffeeChatCommand): CoffeeChatSessionSummary
}

data class RequestCoffeeChatCommand(
    val requesterId: UUID,
    val blogSlug: String,
    val originPostId: UUID?,
    val applicationMessage: String,
)

interface ManageCoffeeChatSessionUseCase {
    fun accept(accountId: UUID, sessionId: UUID): CoffeeChatSessionSummary
    fun decline(accountId: UUID, sessionId: UUID, reason: String?): CoffeeChatSessionSummary
    fun cancel(accountId: UUID, sessionId: UUID): CoffeeChatSessionSummary
    fun complete(accountId: UUID, sessionId: UUID): CoffeeChatSessionSummary
    fun markRead(accountId: UUID, sessionId: UUID)
}

interface GetCoffeeChatUnreadCountQuery {
    fun unreadCount(accountId: UUID): Long
}

interface ExpirePendingCoffeeChatsUseCase {
    fun expireOverdue(): Int
}
