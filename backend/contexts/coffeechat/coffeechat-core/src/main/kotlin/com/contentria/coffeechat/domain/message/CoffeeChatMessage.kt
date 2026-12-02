package com.contentria.coffeechat.domain.message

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
import java.time.Instant
import java.util.UUID

enum class CoffeeChatMessageKind {
    TEXT,
    SYSTEM,
}

/** 커피챗 세션 안에서 주고받은 개별 텍스트 메시지 또는 상태 안내 시스템 메시지 엔티티입니다. */
@Entity
@NamedQuery(
    name = "CoffeeChatMessage.findPageForSession",
    query = "select m from CoffeeChatMessage m where m.sessionId = ?1 and " +
        "(m.createdAt < ?2 or (m.createdAt = ?2 and m.id < ?3)) " +
        "order by m.createdAt desc, m.id desc limit 31",
)
@Table(name = "messages", schema = CoffeeChatSchema.NAME)
class CoffeeChatMessage private constructor(
    id: UUID,
    sessionId: UUID,
    senderId: UUID,
    kind: CoffeeChatMessageKind,
    body: String,
    createdAt: Instant,
) {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    @Column(name = "session_id", nullable = false, updatable = false)
    val sessionId: UUID = sessionId

    @Column(name = "sender_id", nullable = false, updatable = false)
    val senderId: UUID = senderId

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, updatable = false, length = 20)
    val kind: CoffeeChatMessageKind = kind

    @Column(name = "body", nullable = false, updatable = false, length = MAX_LENGTH)
    val body: String = body

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = createdAt

    override fun equals(other: Any?): Boolean =
        this === other || (other is CoffeeChatMessage && id == other.id)

    override fun hashCode(): Int = id.hashCode()

    companion object {
        const val MAX_LENGTH = 2000

        fun text(sessionId: UUID, senderId: UUID, rawBody: String, at: Instant): CoffeeChatMessage {
            val trimmed = rawBody.trim()
            if (trimmed.isEmpty() || trimmed.length > MAX_LENGTH) {
                throw CoffeeChatDomainException.InvalidMessageBody()
            }
            return CoffeeChatMessage(Ids.newId(), sessionId, senderId, CoffeeChatMessageKind.TEXT, trimmed, at)
        }

        fun system(sessionId: UUID, actorId: UUID, body: String, at: Instant): CoffeeChatMessage =
            CoffeeChatMessage(Ids.newId(), sessionId, actorId, CoffeeChatMessageKind.SYSTEM, body, at)
    }
}
