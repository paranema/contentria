package com.contentria.notification.domain.push

import com.contentria.notification.domain.NotificationSchema
import com.contentria.shared.id.Ids
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.time.Instant
import java.util.UUID

/**
 * 회원의 모바일 기기에 발급된 Expo Push Token을 보관하는 엔티티입니다.
 * 동일 기기에서 다른 계정으로 로그인하면 토큰 소유자를 새 계정으로 갱신합니다.
 */
@Entity
@Table(
    name = "push_tokens",
    schema = NotificationSchema.NAME,
    uniqueConstraints = [UniqueConstraint(name = "uq_push_tokens_token", columnNames = ["token"])],
)
class PushToken private constructor(
    id: UUID,
    accountId: UUID,
    token: String,
    platform: PushPlatform,
    createdAt: Instant,
    updatedAt: Instant,
) {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    @Column(name = "account_id", nullable = false)
    var accountId: UUID = accountId
        protected set

    @Column(name = "token", nullable = false, updatable = false, length = 255)
    val token: String = token

    @Enumerated(EnumType.STRING)
    @Column(name = "platform", nullable = false, length = 16)
    var platform: PushPlatform = platform
        protected set

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = createdAt

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = updatedAt
        protected set

    fun reassign(accountId: UUID, platform: PushPlatform, at: Instant) {
        this.accountId = accountId
        this.platform = platform
        this.updatedAt = at
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is PushToken && id == other.id)

    override fun hashCode(): Int = id.hashCode()

    companion object {
        private val EXPO_TOKEN_PATTERN = Regex("^(ExponentPushToken|ExpoPushToken)\\[[A-Za-z0-9._-]+]$")

        fun isValidExpoToken(token: String): Boolean =
            token.length <= 255 && EXPO_TOKEN_PATTERN.matches(token)

        fun register(accountId: UUID, token: String, platform: PushPlatform, at: Instant): PushToken {
            require(isValidExpoToken(token)) { "Invalid Expo push token format" }
            return PushToken(Ids.newId(), accountId, token, platform, at, at)
        }
    }
}
