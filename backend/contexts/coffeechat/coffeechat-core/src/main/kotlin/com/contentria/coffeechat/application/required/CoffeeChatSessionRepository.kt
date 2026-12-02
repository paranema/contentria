package com.contentria.coffeechat.application.required

import com.contentria.coffeechat.domain.session.CoffeeChatSession
import com.contentria.coffeechat.domain.session.CoffeeChatStatus
import org.springframework.data.repository.Repository
import java.time.Instant
import java.util.UUID

interface CoffeeChatSessionRepository : Repository<CoffeeChatSession, UUID> {
    fun findById(id: UUID): CoffeeChatSession?
    fun save(session: CoffeeChatSession): CoffeeChatSession
    fun findOpenByBlogAndGuest(blogId: UUID, guestId: UUID): CoffeeChatSession?
    fun findPageForParticipant(
        accountId: UUID,
        statuses: Collection<CoffeeChatStatus>,
        afterAt: Instant,
        afterId: UUID,
    ): List<CoffeeChatSession>
    fun findAllOpenOrUnreadCandidates(accountId: UUID): List<CoffeeChatSession>
    fun existsByBlogIdAndStatus(blogId: UUID, status: CoffeeChatStatus): Boolean
}
