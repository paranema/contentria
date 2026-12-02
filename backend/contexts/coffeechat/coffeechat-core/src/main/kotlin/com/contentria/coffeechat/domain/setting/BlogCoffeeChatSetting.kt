package com.contentria.coffeechat.domain.setting

import com.contentria.coffeechat.domain.CoffeeChatDomainException
import com.contentria.coffeechat.domain.CoffeeChatSchema
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

enum class CoffeeChatAudience {
    ANYONE,
    SUBSCRIBERS_ONLY,
}

/**
 * 개별 블로그 단위의 커피챗 허용 설정 애그리거트입니다.
 * 기본값은 비활성(`enabled = false`)이며 블로거가 명시적으로 켰을 때만 신청 창구가 열립니다.
 */
@Entity
@Table(name = "blog_settings", schema = CoffeeChatSchema.NAME)
class BlogCoffeeChatSetting private constructor(
    blogId: UUID,
    ownerId: UUID,
    enabled: Boolean,
    audience: CoffeeChatAudience,
    intro: String?,
    createdAt: Instant,
    updatedAt: Instant,
) {

    @Id
    @Column(name = "blog_id", nullable = false, updatable = false)
    val blogId: UUID = blogId

    @Column(name = "owner_id", nullable = false)
    var ownerId: UUID = ownerId
        protected set

    @Column(name = "enabled", nullable = false)
    var enabled: Boolean = enabled
        protected set

    @Enumerated(EnumType.STRING)
    @Column(name = "audience", nullable = false, length = 20)
    var audience: CoffeeChatAudience = audience
        protected set

    @Column(name = "intro", length = INTRO_MAX_LENGTH)
    var intro: String? = intro
        protected set

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = createdAt

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = updatedAt
        protected set

    fun update(
        ownerId: UUID,
        enabled: Boolean,
        audience: CoffeeChatAudience,
        rawIntro: String?,
        at: Instant,
    ) {
        this.ownerId = ownerId
        this.enabled = enabled
        this.audience = audience
        this.intro = normalizeIntro(rawIntro)
        this.updatedAt = at
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is BlogCoffeeChatSetting && blogId == other.blogId)

    override fun hashCode(): Int = blogId.hashCode()

    companion object {
        const val INTRO_MAX_LENGTH = 500

        fun create(
            blogId: UUID,
            ownerId: UUID,
            enabled: Boolean,
            audience: CoffeeChatAudience,
            rawIntro: String?,
            at: Instant,
        ): BlogCoffeeChatSetting = BlogCoffeeChatSetting(
            blogId = blogId,
            ownerId = ownerId,
            enabled = enabled,
            audience = audience,
            intro = normalizeIntro(rawIntro),
            createdAt = at,
            updatedAt = at,
        )

        private fun normalizeIntro(raw: String?): String? {
            val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            if (trimmed.length > INTRO_MAX_LENGTH) throw CoffeeChatDomainException.InvalidIntroLength()
            return trimmed
        }
    }
}
