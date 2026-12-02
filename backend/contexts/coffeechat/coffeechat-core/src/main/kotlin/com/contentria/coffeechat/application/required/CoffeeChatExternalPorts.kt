package com.contentria.coffeechat.application.required

import com.contentria.coffeechat.api.event.CoffeeChatAccepted
import com.contentria.coffeechat.api.event.CoffeeChatDeclined
import com.contentria.coffeechat.api.event.CoffeeChatRequested
import com.contentria.coffeechat.application.provided.CoffeeChatMessageView
import java.time.Instant
import java.util.UUID

/** 회원 컨텍스트의 계정 활성 상태를 확인하는 번역 포트입니다. */
interface CoffeeChatAccountPort {
    fun isActive(accountId: UUID): Boolean
}

/** 출판 컨텍스트의 블로그 소유자 및 게시글 발행 여부를 확인하는 번역 포트입니다. */
interface CoffeeChatBlogPort {
    fun findBlogBySlug(slug: String): TargetBlog?
    fun isPublishedPostOfBlog(postId: UUID, blogId: UUID): Boolean
}

data class TargetBlog(
    val blogId: UUID,
    val slug: String,
    val ownerId: UUID,
)

/** 상호작용 컨텍스트의 구독 여부를 확인하는 번역 포트입니다. */
interface CoffeeChatSubscriptionPort {
    fun isSubscribed(subscriberId: UUID, blogId: UUID): Boolean
}

/** 도메인 이벤트를 아웃박스에 기록하는 아웃바운드 포트입니다. */
interface CoffeeChatEventsPort {
    fun requested(event: CoffeeChatRequested)
    fun accepted(event: CoffeeChatAccepted)
    fun declined(event: CoffeeChatDeclined)
}

/** 만료 기한이 지난 대기 세션을 일괄 정리하는 영속성 포트입니다. */
interface CoffeeChatExpirationWriter {
    fun expirePendingBefore(now: Instant): Int
}

data class CanceledPendingSession(
    val sessionId: UUID,
    val hostId: UUID,
    val guestId: UUID,
)

/** 삭제된 블로그의 커피챗 설정 행을 지우고 대기 중인 신청 세션을 일괄 취소 처리하는 영속성 포트입니다. */
interface CoffeeChatBlogCleanupWriter {
    fun cleanUpForDeletedBlog(blogId: UUID, now: Instant): List<CanceledPendingSession>
}

/** 접속 중인 참여자에게 실시간 SSE 이벤트를 전송하는 포트입니다. */
interface CoffeeChatRealtimePort {
    fun publishSessionUpdated(recipients: Set<UUID>, sessionId: UUID, status: String)
    fun publishMessageCreated(recipients: Set<UUID>, message: CoffeeChatMessageView)
    fun publishSessionRead(recipients: Set<UUID>, sessionId: UUID, readerId: UUID, readAt: Instant)
}
