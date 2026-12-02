package com.contentria.coffeechat.domain.session

import com.contentria.coffeechat.domain.CoffeeChatDomainException
import com.contentria.coffeechat.domain.CoffeeChatSchema
import com.contentria.shared.id.Ids
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.NamedQuery
import jakarta.persistence.Table
import java.time.Duration
import java.time.Instant
import java.util.UUID

enum class CoffeeChatStatus {
    PENDING,
    ACTIVE,
    COMPLETED,
    DECLINED,
    CANCELED,
    EXPIRED;

    val isOpen: Boolean get() = this == PENDING || this == ACTIVE
    val isClosed: Boolean get() = !isOpen
}

enum class CoffeeChatPricingType {
    FREE,
    PAID,
}

/**
 * 호스트(블로거)와 게스트(독자) 사이의 1:1 커피챗 세션 애그리거트입니다.
 * 향후 유료 커피챗 도입을 고려해 호스트·게스트 역할, 요금 구분 스냅샷, 세부 종료 상태를 분리해 관리합니다.
 */
@Entity
@NamedQuery(
    name = "CoffeeChatSession.findOpenByBlogAndGuest",
    query = "select s from CoffeeChatSession s where s.blogId = ?1 and s.guestId = ?2 and " +
        "s.status in (com.contentria.coffeechat.domain.session.CoffeeChatStatus.PENDING, " +
        "com.contentria.coffeechat.domain.session.CoffeeChatStatus.ACTIVE)",
)
@NamedQuery(
    name = "CoffeeChatSession.findPageForParticipant",
    query = "select s from CoffeeChatSession s where (s.hostId = ?1 or s.guestId = ?1) and s.status in ?2 and " +
        "(s.lastMessageAt < ?3 or (s.lastMessageAt = ?3 and s.id < ?4)) " +
        "order by s.lastMessageAt desc, s.id desc limit 21",
)
@NamedQuery(
    name = "CoffeeChatSession.findAllOpenOrUnreadCandidates",
    query = "select s from CoffeeChatSession s where s.hostId = ?1 or s.guestId = ?1",
)
@Table(name = "sessions", schema = CoffeeChatSchema.NAME)
class CoffeeChatSession private constructor(
    id: UUID,
    blogId: UUID,
    hostId: UUID,
    guestId: UUID,
    originPostId: UUID?,
    status: CoffeeChatStatus,
    pricingType: CoffeeChatPricingType,
    applicationMessage: String,
    expiresAt: Instant,
    guestLastReadAt: Instant?,
    lastMessageAt: Instant,
    lastMessagePreview: String?,
    createdAt: Instant,
    updatedAt: Instant,
) {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    @Column(name = "blog_id", nullable = false, updatable = false)
    val blogId: UUID = blogId

    @Column(name = "host_id", nullable = false, updatable = false)
    val hostId: UUID = hostId

    @Column(name = "guest_id", nullable = false, updatable = false)
    val guestId: UUID = guestId

    @Column(name = "origin_post_id", updatable = false)
    val originPostId: UUID? = originPostId

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    var status: CoffeeChatStatus = status
        protected set

    @Enumerated(EnumType.STRING)
    @Column(name = "pricing_type", nullable = false, updatable = false, length = 20)
    val pricingType: CoffeeChatPricingType = pricingType

    @Column(name = "application_message", nullable = false, updatable = false, length = APPLICATION_MAX_LENGTH)
    val applicationMessage: String = applicationMessage

    @Column(name = "decline_reason", length = DECLINE_REASON_MAX_LENGTH)
    var declineReason: String? = null
        protected set

    @Column(name = "closed_by")
    var closedBy: UUID? = null
        protected set

    @Column(name = "expires_at", nullable = false, updatable = false)
    val expiresAt: Instant = expiresAt

    @Column(name = "accepted_at")
    var acceptedAt: Instant? = null
        protected set

    @Column(name = "closed_at")
    var closedAt: Instant? = null
        protected set

    @Column(name = "host_last_read_at")
    var hostLastReadAt: Instant? = null
        protected set

    @Column(name = "guest_last_read_at")
    var guestLastReadAt: Instant? = guestLastReadAt
        protected set

    @Column(name = "last_message_at", nullable = false)
    var lastMessageAt: Instant = lastMessageAt
        protected set

    @Column(name = "last_message_preview", length = PREVIEW_MAX_LENGTH)
    var lastMessagePreview: String? = lastMessagePreview
        protected set

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = createdAt

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = updatedAt
        protected set

    fun isParticipant(accountId: UUID): Boolean = accountId == hostId || accountId == guestId

    fun counterpartOf(accountId: UUID): UUID {
        ensureParticipant(accountId)
        return if (accountId == hostId) guestId else hostId
    }

    /** 호출자 관점에서 확인하지 않은 신청서나 새 메시지가 남아 있는지 판별합니다. */
    fun hasUnreadFor(accountId: UUID): Boolean {
        if (!isParticipant(accountId)) return false
        val lastRead = if (accountId == hostId) hostLastReadAt else guestLastReadAt
        return when (status) {
            CoffeeChatStatus.PENDING -> accountId == hostId && lastRead == null
            CoffeeChatStatus.ACTIVE, CoffeeChatStatus.COMPLETED, CoffeeChatStatus.DECLINED ->
                lastRead == null || lastMessageAt.isAfter(lastRead)
            CoffeeChatStatus.CANCELED, CoffeeChatStatus.EXPIRED -> false
        }
    }

    /** 호스트가 대기 중인 커피챗 신청을 수락합니다. 만료 시각이 지난 신청은 수락할 수 없습니다. */
    fun accept(byAccountId: UUID, at: Instant) {
        if (byAccountId != hostId) throw CoffeeChatDomainException.OnlyHostAllowed()
        if (status != CoffeeChatStatus.PENDING) {
            throw CoffeeChatDomainException.InvalidSessionState("Only PENDING sessions can be accepted.")
        }
        if (!at.isBefore(expiresAt)) {
            status = CoffeeChatStatus.EXPIRED
            closedAt = at
            updatedAt = at
            throw CoffeeChatDomainException.InvalidSessionState("Coffee chat request has already expired.")
        }
        status = CoffeeChatStatus.ACTIVE
        acceptedAt = at
        hostLastReadAt = at
        lastMessageAt = at
        lastMessagePreview = ACCEPTED_PREVIEW
        updatedAt = at
    }

    /** 호스트가 대기 중인 커피챗 신청을 거절합니다. */
    fun decline(byAccountId: UUID, rawReason: String?, at: Instant) {
        if (byAccountId != hostId) throw CoffeeChatDomainException.OnlyHostAllowed()
        if (status != CoffeeChatStatus.PENDING) {
            throw CoffeeChatDomainException.InvalidSessionState("Only PENDING sessions can be declined.")
        }
        val reason = rawReason?.trim()?.takeIf { it.isNotEmpty() }
        if (reason != null && reason.length > DECLINE_REASON_MAX_LENGTH) {
            throw CoffeeChatDomainException.InvalidDeclineReason()
        }
        status = CoffeeChatStatus.DECLINED
        declineReason = reason
        closedBy = hostId
        closedAt = at
        hostLastReadAt = at
        lastMessageAt = at
        lastMessagePreview = reason?.let { previewOf(it) } ?: DECLINED_PREVIEW
        updatedAt = at
    }

    /** 게스트가 아직 수락되지 않은 커피챗 신청을 취소합니다. */
    fun cancel(byAccountId: UUID, at: Instant) {
        if (byAccountId != guestId) throw CoffeeChatDomainException.OnlyGuestAllowed()
        if (status != CoffeeChatStatus.PENDING) {
            throw CoffeeChatDomainException.InvalidSessionState("Only PENDING sessions can be canceled.")
        }
        status = CoffeeChatStatus.CANCELED
        closedBy = guestId
        closedAt = at
        guestLastReadAt = at
        updatedAt = at
    }

    /** 호스트('커피챗 종료') 또는 게스트('상담 마무리')가 진행 중인 대화를 단독으로 완료 처리합니다. */
    fun complete(byAccountId: UUID, at: Instant) {
        ensureParticipant(byAccountId)
        if (status != CoffeeChatStatus.ACTIVE) {
            throw CoffeeChatDomainException.InvalidSessionState("Only ACTIVE sessions can be completed.")
        }
        status = CoffeeChatStatus.COMPLETED
        closedBy = byAccountId
        closedAt = at
        markReadInternal(byAccountId, at)
        lastMessageAt = at
        lastMessagePreview = if (byAccountId == hostId) COMPLETED_BY_HOST_PREVIEW else COMPLETED_BY_GUEST_PREVIEW
        updatedAt = at
    }

    /** 대화 진행 중인 세션에 새 메시지가 등록될 때 최신 메시지 요약과 발신자 읽음 시각을 갱신합니다. */
    fun onMessageSent(senderId: UUID, messageBody: String, at: Instant) {
        ensureParticipant(senderId)
        if (status != CoffeeChatStatus.ACTIVE) {
            throw CoffeeChatDomainException.InvalidSessionState("Messages can only be sent in ACTIVE sessions.")
        }
        lastMessageAt = at
        lastMessagePreview = previewOf(messageBody)
        markReadInternal(senderId, at)
        updatedAt = at
    }

    /** 참여자가 대화방을 열람했을 때 읽음 시각을 갱신합니다. */
    fun markRead(byAccountId: UUID, at: Instant): Boolean {
        ensureParticipant(byAccountId)
        val effectiveAt = if (lastMessageAt.isAfter(at)) lastMessageAt else at
        val previous = if (byAccountId == hostId) hostLastReadAt else guestLastReadAt
        if (previous != null && !effectiveAt.isAfter(previous)) return false
        markReadInternal(byAccountId, effectiveAt)
        updatedAt = at
        return true
    }

    private fun markReadInternal(accountId: UUID, at: Instant) {
        if (accountId == hostId) {
            if (hostLastReadAt == null || at.isAfter(hostLastReadAt)) hostLastReadAt = at
        } else {
            if (guestLastReadAt == null || at.isAfter(guestLastReadAt)) guestLastReadAt = at
        }
    }

    private fun ensureParticipant(accountId: UUID) {
        if (!isParticipant(accountId)) throw CoffeeChatDomainException.NotParticipant()
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is CoffeeChatSession && id == other.id)

    override fun hashCode(): Int = id.hashCode()

    companion object {
        const val APPLICATION_MIN_LENGTH = 10
        const val APPLICATION_MAX_LENGTH = 1000
        const val DECLINE_REASON_MAX_LENGTH = 300
        const val PREVIEW_MAX_LENGTH = 200
        val PENDING_EXPIRATION: Duration = Duration.ofDays(7)

        const val ACCEPTED_PREVIEW = "커피챗이 수락되었습니다. 대화를 시작해보세요."
        const val DECLINED_PREVIEW = "커피챗 신청이 거절되었습니다."
        const val COMPLETED_BY_HOST_PREVIEW = "블로거가 커피챗을 종료했습니다."
        const val COMPLETED_BY_GUEST_PREVIEW = "신청자가 상담을 마무리했습니다."

        fun request(
            blogId: UUID,
            hostId: UUID,
            guestId: UUID,
            originPostId: UUID?,
            rawApplicationMessage: String,
            at: Instant,
        ): CoffeeChatSession {
            if (hostId == guestId) throw CoffeeChatDomainException.SelfApplicationNotAllowed()
            val message = rawApplicationMessage.trim()
            if (message.length !in APPLICATION_MIN_LENGTH..APPLICATION_MAX_LENGTH) {
                throw CoffeeChatDomainException.InvalidApplicationMessage()
            }
            return CoffeeChatSession(
                id = Ids.newId(),
                blogId = blogId,
                hostId = hostId,
                guestId = guestId,
                originPostId = originPostId,
                status = CoffeeChatStatus.PENDING,
                pricingType = CoffeeChatPricingType.FREE,
                applicationMessage = message,
                expiresAt = at.plus(PENDING_EXPIRATION),
                guestLastReadAt = at,
                lastMessageAt = at,
                lastMessagePreview = previewOf(message),
                createdAt = at,
                updatedAt = at,
            )
        }

        internal fun previewOf(text: String): String {
            val singleLine = text.trim().replace(Regex("\\s+"), " ")
            return if (singleLine.length <= PREVIEW_MAX_LENGTH) singleLine
            else singleLine.take(PREVIEW_MAX_LENGTH - 1) + "…"
        }
    }
}
