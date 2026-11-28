package com.contentria.member.domain.session

import com.contentria.member.domain.MemberSchema
import com.contentria.member.domain.Sha256
import com.contentria.shared.id.Ids
import com.contentria.shared.persistence.AuditableEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.UUID

/**
 * 활성 상태의 단일 리프레시 토큰 애그리거트입니다 (`docs/conventions/security.md`, 리프레시 토큰 회전).
 *
 * 계정을 ID로만 참조하며 계정과 독립적인 주기로 생성·소멸합니다.
 * 데이터베이스에는 토큰 해시만 저장하며, 무기명 자격증명인 원문 값은 발급 응답에서만 전달됩니다.
 */
@Entity
@Table(name = "refresh_tokens", schema = MemberSchema.NAME)
class RefreshToken private constructor(
    id: UUID,
    accountId: UUID,
    tokenHash: String,
    expiresAt: Instant,
) : AuditableEntity() {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    @Column(name = "account_id", nullable = false, updatable = false)
    val accountId: UUID = accountId

    @Column(name = "token_hash", nullable = false, updatable = false, unique = true, length = 64)
    val tokenHash: String = tokenHash

    @Column(name = "expires_at", nullable = false, updatable = false)
    val expiresAt: Instant = expiresAt

    fun isUsableAt(now: Instant): Boolean = now.isBefore(expiresAt)

    override fun equals(other: Any?): Boolean =
        this === other || (other is RefreshToken && id == other.id)

    override fun hashCode(): Int = id.hashCode()

    /** 저장할 리프레시 토큰 엔티티와 클라이언트에 전달할 원문 값을 함께 보관합니다. */
    class Issued(val token: RefreshToken, val rawValue: String)

    companion object {

        private val random = SecureRandom()

        fun issue(accountId: UUID, now: Instant, ttl: Duration): Issued {
            val bytes = ByteArray(32).also(random::nextBytes)
            val raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
            val token = RefreshToken(Ids.newId(), accountId, hashOf(raw), now.plus(ttl))
            return Issued(token, raw)
        }

        fun hashOf(rawValue: String): String = Sha256.hex(rawValue)
    }
}
