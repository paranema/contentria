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

data class CanceledCoffeeChatNotice(
    val sessionId: UUID,
    val recipients: Set<UUID>,
)

/** 삭제된 블로그의 커피챗 설정을 지우고 대기(`PENDING`) 세션을 일괄 취소하는 유스케이스입니다. */
interface CleanUpDeletedBlogCoffeeChatUseCase {
    fun cleanUpDeletedBlog(blogId: UUID): List<CanceledCoffeeChatNotice>
    fun notifyBlogDeleted(notices: List<CanceledCoffeeChatNotice>)
}
