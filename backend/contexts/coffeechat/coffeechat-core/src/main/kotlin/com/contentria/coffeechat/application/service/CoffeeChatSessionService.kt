package com.contentria.coffeechat.application.service

import com.contentria.coffeechat.api.CoffeeChatListFilter
import com.contentria.coffeechat.api.CoffeeChatSessionPage
import com.contentria.coffeechat.api.CoffeeChatSessionSummary
import com.contentria.coffeechat.api.GetMyCoffeeChatsQuery
import com.contentria.coffeechat.api.HasActiveBlogCoffeeChatsQuery
import com.contentria.coffeechat.api.event.CoffeeChatAccepted
import com.contentria.coffeechat.api.event.CoffeeChatDeclined
import com.contentria.coffeechat.api.event.CoffeeChatRequested
import com.contentria.coffeechat.application.provided.CanceledCoffeeChatNotice
import com.contentria.coffeechat.application.provided.CleanUpDeletedBlogCoffeeChatUseCase
import com.contentria.coffeechat.application.provided.CoffeeChatUseCaseException
import com.contentria.coffeechat.application.provided.ExpirePendingCoffeeChatsUseCase
import com.contentria.coffeechat.application.provided.GetCoffeeChatUnreadCountQuery
import com.contentria.coffeechat.application.provided.ManageCoffeeChatSessionUseCase
import com.contentria.coffeechat.application.provided.RequestCoffeeChatCommand
import com.contentria.coffeechat.application.provided.RequestCoffeeChatUseCase
import com.contentria.coffeechat.application.required.BlogCoffeeChatSettingRepository
import com.contentria.coffeechat.application.required.CoffeeChatAccountPort
import com.contentria.coffeechat.application.required.CoffeeChatBlogCleanupWriter
import com.contentria.coffeechat.application.required.CoffeeChatBlogPort
import com.contentria.coffeechat.application.required.CoffeeChatEventsPort
import com.contentria.coffeechat.application.required.CoffeeChatExpirationWriter
import com.contentria.coffeechat.application.required.CoffeeChatMessageRepository
import com.contentria.coffeechat.application.required.CoffeeChatRealtimePort
import com.contentria.coffeechat.application.required.CoffeeChatSessionRepository
import com.contentria.coffeechat.application.required.CoffeeChatSubscriptionPort
import com.contentria.coffeechat.domain.CoffeeChatDomainException
import com.contentria.coffeechat.domain.message.CoffeeChatMessage
import com.contentria.coffeechat.domain.session.CoffeeChatSession
import com.contentria.coffeechat.domain.session.CoffeeChatStatus
import com.contentria.coffeechat.domain.setting.CoffeeChatAudience
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionOperations
import java.time.Clock
import java.util.UUID

/** 커피챗 신청, 수락·거절·취소·종료, 읽음 처리 및 세션 목록 조회를 조율합니다. */
@Service
class CoffeeChatSessionService(
    private val settings: BlogCoffeeChatSettingRepository,
    private val sessions: CoffeeChatSessionRepository,
    private val messages: CoffeeChatMessageRepository,
    private val expirationWriter: CoffeeChatExpirationWriter,
    private val blogCleanupWriter: CoffeeChatBlogCleanupWriter,
    private val accounts: CoffeeChatAccountPort,
    private val blogs: CoffeeChatBlogPort,
    private val subscriptions: CoffeeChatSubscriptionPort,
    private val events: CoffeeChatEventsPort,
    private val realtime: CoffeeChatRealtimePort,
    private val transactions: TransactionOperations,
    private val clock: Clock,
) : RequestCoffeeChatUseCase,
    ManageCoffeeChatSessionUseCase,
    GetCoffeeChatUnreadCountQuery,
    ExpirePendingCoffeeChatsUseCase,
    CleanUpDeletedBlogCoffeeChatUseCase,
    HasActiveBlogCoffeeChatsQuery,
    GetMyCoffeeChatsQuery {

    override fun request(command: RequestCoffeeChatCommand): CoffeeChatSessionSummary {
        if (!accounts.isActive(command.requesterId)) throw CoffeeChatUseCaseException.AccountNotActive()
        val blog = blogs.findBlogBySlug(command.blogSlug) ?: throw CoffeeChatUseCaseException.BlogNotFound()
        if (blog.ownerId == command.requesterId) throw CoffeeChatDomainException.SelfApplicationNotAllowed()
        if (!accounts.isActive(blog.ownerId)) throw CoffeeChatUseCaseException.CoffeeChatDisabled()

        if (command.originPostId != null && !blogs.isPublishedPostOfBlog(command.originPostId, blog.blogId)) {
            throw CoffeeChatUseCaseException.InvalidOriginPost()
        }

        val setting = settings.findByBlogId(blog.blogId)
        if (setting == null || !setting.enabled) {
            throw CoffeeChatUseCaseException.CoffeeChatDisabled()
        }
        if (setting.audience == CoffeeChatAudience.SUBSCRIBERS_ONLY &&
            !subscriptions.isSubscribed(command.requesterId, blog.blogId)
        ) {
            throw CoffeeChatUseCaseException.SubscriptionRequired()
        }

        sessions.findOpenByBlogAndGuest(blog.blogId, command.requesterId)?.let { existing ->
            throw CoffeeChatUseCaseException.DuplicateOpenSession(existing.id)
        }

        val created = try {
            transactions.execute {
                val now = clock.instant()
                val session = sessions.save(
                    CoffeeChatSession.request(
                        blogId = blog.blogId,
                        hostId = blog.ownerId,
                        guestId = command.requesterId,
                        originPostId = command.originPostId,
                        rawApplicationMessage = command.applicationMessage,
                        at = now,
                    ),
                )
                events.requested(
                    CoffeeChatRequested(
                        sessionId = session.id,
                        blogId = session.blogId,
                        hostId = session.hostId,
                        guestId = session.guestId,
                        originPostId = session.originPostId,
                        applicationMessage = session.applicationMessage,
                        requestedAt = now,
                    ),
                )
                session
            }!!
        } catch (ex: DataIntegrityViolationException) {
            val existing = sessions.findOpenByBlogAndGuest(blog.blogId, command.requesterId)
                ?: throw ex
            throw CoffeeChatUseCaseException.DuplicateOpenSession(existing.id)
        }

        realtime.publishSessionUpdated(
            recipients = setOf(created.hostId, created.guestId),
            sessionId = created.id,
            status = created.status.name,
        )
        return created.toSummaryFor(command.requesterId)
    }

    override fun accept(accountId: UUID, sessionId: UUID): CoffeeChatSessionSummary {
        if (!accounts.isActive(accountId)) throw CoffeeChatUseCaseException.AccountNotActive()
        val updated = transactions.execute {
            val now = clock.instant()
            val session = findParticipantSession(accountId, sessionId)
            session.accept(accountId, now)
            messages.save(CoffeeChatMessage.system(session.id, accountId, CoffeeChatSession.ACCEPTED_PREVIEW, now))
            events.accepted(
                CoffeeChatAccepted(
                    sessionId = session.id,
                    blogId = session.blogId,
                    hostId = session.hostId,
                    guestId = session.guestId,
                    originPostId = session.originPostId,
                    acceptedAt = now,
                ),
            )
            session
        }!!

        realtime.publishSessionUpdated(
            recipients = setOf(updated.hostId, updated.guestId),
            sessionId = updated.id,
            status = updated.status.name,
        )
        return updated.toSummaryFor(accountId)
    }

    override fun decline(accountId: UUID, sessionId: UUID, reason: String?): CoffeeChatSessionSummary {
        if (!accounts.isActive(accountId)) throw CoffeeChatUseCaseException.AccountNotActive()
        val updated = transactions.execute {
            val now = clock.instant()
            val session = findParticipantSession(accountId, sessionId)
            session.decline(accountId, reason, now)
            events.declined(
                CoffeeChatDeclined(
                    sessionId = session.id,
                    blogId = session.blogId,
                    hostId = session.hostId,
                    guestId = session.guestId,
                    originPostId = session.originPostId,
                    declineReason = session.declineReason,
                    declinedAt = now,
                ),
            )
            session
        }!!

        realtime.publishSessionUpdated(
            recipients = setOf(updated.hostId, updated.guestId),
            sessionId = updated.id,
            status = updated.status.name,
        )
        return updated.toSummaryFor(accountId)
    }

    override fun cancel(accountId: UUID, sessionId: UUID): CoffeeChatSessionSummary {
        val updated = transactions.execute {
            val now = clock.instant()
            val session = findParticipantSession(accountId, sessionId)
            session.cancel(accountId, now)
            session
        }!!

        realtime.publishSessionUpdated(
            recipients = setOf(updated.hostId, updated.guestId),
            sessionId = updated.id,
            status = updated.status.name,
        )
        return updated.toSummaryFor(accountId)
    }

    override fun complete(accountId: UUID, sessionId: UUID): CoffeeChatSessionSummary {
        val updated = transactions.execute {
            val now = clock.instant()
            val session = findParticipantSession(accountId, sessionId)
            session.complete(accountId, now)
            val systemBody = if (accountId == session.hostId) {
                CoffeeChatSession.COMPLETED_BY_HOST_PREVIEW
            } else {
                CoffeeChatSession.COMPLETED_BY_GUEST_PREVIEW
            }
            messages.save(CoffeeChatMessage.system(session.id, accountId, systemBody, now))
            session
        }!!

        realtime.publishSessionUpdated(
            recipients = setOf(updated.hostId, updated.guestId),
            sessionId = updated.id,
            status = updated.status.name,
        )
        return updated.toSummaryFor(accountId)
    }

    override fun markRead(accountId: UUID, sessionId: UUID) {
        val outcome = transactions.execute {
            val now = clock.instant()
            val session = findParticipantSession(accountId, sessionId)
            val changed = session.markRead(accountId, now)
            val readAt = if (accountId == session.hostId) session.hostLastReadAt else session.guestLastReadAt
            Triple(session, changed, readAt)
        }!!
        val (session, changed, readAt) = outcome
        if (changed && readAt != null) {
            realtime.publishSessionRead(
                recipients = setOf(session.hostId, session.guestId),
                sessionId = session.id,
                readerId = accountId,
                readAt = readAt,
            )
        }
    }

    @Transactional(readOnly = true)
    override fun unreadCount(accountId: UUID): Long =
        sessions.findAllOpenOrUnreadCandidates(accountId).count { it.hasUnreadFor(accountId) }.toLong()

    @Transactional
    override fun expireOverdue(): Int = expirationWriter.expirePendingBefore(clock.instant())

    @Transactional(readOnly = true)
    override fun list(accountId: UUID, filter: CoffeeChatListFilter, cursor: String?): CoffeeChatSessionPage {
        val after = CoffeeChatCursor.decodeOrInitial(cursor)
        val rows = sessions.findPageForParticipant(accountId, statusesOf(filter), after.at, after.id)
        val shown = rows.take(CoffeeChatSessionPage.SIZE)
        val next = if (rows.size > CoffeeChatSessionPage.SIZE) {
            shown.last().let { CoffeeChatCursor(it.lastMessageAt, it.id).encode() }
        } else {
            null
        }
        return CoffeeChatSessionPage(shown.map { it.toSummaryFor(accountId) }, next)
    }

    @Transactional(readOnly = true)
    override fun get(accountId: UUID, sessionId: UUID): CoffeeChatSessionSummary? =
        sessions.findById(sessionId)
            ?.takeIf { it.isParticipant(accountId) }
            ?.toSummaryFor(accountId)

    @Transactional(readOnly = true)
    override fun findOpenSessionId(guestId: UUID, blogId: UUID): UUID? =
        sessions.findOpenByBlogAndGuest(blogId, guestId)?.id

    @Transactional(readOnly = true)
    override fun hasActiveSessionsForBlog(blogId: UUID): Boolean =
        sessions.existsByBlogIdAndStatus(blogId, CoffeeChatStatus.ACTIVE)

    @Transactional
    override fun cleanUpDeletedBlog(blogId: UUID): List<CanceledCoffeeChatNotice> =
        blogCleanupWriter.cleanUpForDeletedBlog(blogId, clock.instant()).map {
            CanceledCoffeeChatNotice(sessionId = it.sessionId, recipients = setOf(it.hostId, it.guestId))
        }

    override fun notifyBlogDeleted(notices: List<CanceledCoffeeChatNotice>) {
        notices.forEach { notice ->
            realtime.publishSessionUpdated(
                recipients = notice.recipients,
                sessionId = notice.sessionId,
                status = CoffeeChatStatus.CANCELED.name,
            )
        }
    }

    private fun findParticipantSession(accountId: UUID, sessionId: UUID): CoffeeChatSession =
        sessions.findById(sessionId)?.takeIf { it.isParticipant(accountId) }
            ?: throw CoffeeChatUseCaseException.SessionNotFound()

    private fun statusesOf(filter: CoffeeChatListFilter): Set<CoffeeChatStatus> = when (filter) {
        CoffeeChatListFilter.ALL -> CoffeeChatStatus.entries.toSet()
        CoffeeChatListFilter.ACTIVE -> setOf(CoffeeChatStatus.ACTIVE)
        CoffeeChatListFilter.PENDING -> setOf(CoffeeChatStatus.PENDING)
        CoffeeChatListFilter.CLOSED -> setOf(
            CoffeeChatStatus.COMPLETED,
            CoffeeChatStatus.DECLINED,
            CoffeeChatStatus.CANCELED,
            CoffeeChatStatus.EXPIRED,
        )
    }

    private fun CoffeeChatSession.toSummaryFor(accountId: UUID) = CoffeeChatSessionSummary(
        sessionId = id,
        blogId = blogId,
        hostId = hostId,
        guestId = guestId,
        originPostId = originPostId,
        status = status.name,
        pricingType = pricingType.name,
        applicationMessage = applicationMessage,
        declineReason = declineReason,
        closedBy = closedBy,
        expiresAt = expiresAt,
        acceptedAt = acceptedAt,
        closedAt = closedAt,
        hostLastReadAt = hostLastReadAt,
        guestLastReadAt = guestLastReadAt,
        lastMessageAt = lastMessageAt,
        lastMessagePreview = lastMessagePreview,
        createdAt = createdAt,
        unread = hasUnreadFor(accountId),
    )
}
