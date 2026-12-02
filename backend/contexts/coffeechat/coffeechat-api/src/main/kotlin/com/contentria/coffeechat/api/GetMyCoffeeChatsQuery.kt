package com.contentria.coffeechat.api

import java.time.Instant
import java.util.UUID

/**
 * 진입점의 화면 조합 계층(`apps/api/composition`)에서 회원 프로필·블로그·게시글 제목과 결합하기 위해
 * 호출자 본인의 커피챗 세션 목록 및 단건을 조회하는 공개 포트입니다.
 */
interface GetMyCoffeeChatsQuery {
    fun list(accountId: UUID, filter: CoffeeChatListFilter, cursor: String?): CoffeeChatSessionPage
    fun get(accountId: UUID, sessionId: UUID): CoffeeChatSessionSummary?
    fun findOpenSessionId(guestId: UUID, blogId: UUID): UUID?
}

/** 블로그 삭제 전 진행 중(`ACTIVE`)인 커피챗 세션 존재 여부를 확인하는 공개 포트입니다. */
interface HasActiveBlogCoffeeChatsQuery {
    fun hasActiveSessionsForBlog(blogId: UUID): Boolean
}

enum class CoffeeChatListFilter {
    ALL,
    ACTIVE,
    PENDING,
    CLOSED,
}

data class CoffeeChatSessionPage(
    val items: List<CoffeeChatSessionSummary>,
    val nextCursor: String?,
) {
    companion object {
        const val SIZE = 20
    }
}

data class CoffeeChatSessionSummary(
    val sessionId: UUID,
    val blogId: UUID,
    val hostId: UUID,
    val guestId: UUID,
    val originPostId: UUID?,
    val status: String,
    val pricingType: String,
    val applicationMessage: String,
    val declineReason: String?,
    val closedBy: UUID?,
    val expiresAt: Instant,
    val acceptedAt: Instant?,
    val closedAt: Instant?,
    val hostLastReadAt: Instant?,
    val guestLastReadAt: Instant?,
    val lastMessageAt: Instant,
    val lastMessagePreview: String?,
    val createdAt: Instant,
    val unread: Boolean,
)
