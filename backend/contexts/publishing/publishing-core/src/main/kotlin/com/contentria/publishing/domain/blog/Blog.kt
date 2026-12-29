package com.contentria.publishing.domain.blog

import com.contentria.publishing.domain.PublishingSchema
import com.contentria.shared.id.Ids
import com.contentria.shared.persistence.AuditableEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.NamedQuery
import jakarta.persistence.Table
import java.util.Locale
import java.util.UUID

/**
 * 단일 블로그와 소유자 정보를 나타내는 애그리거트입니다.
 *
 * 슬러그는 블로그 주소(`/@{slug}`)로 한 번 정하면 변경할 수 없으며 소유자도 변경되지 않습니다.
 * 다른 블로그와의 비교가 필요한 규칙(슬러그 중복 여부, 소유자당 최대 3개 제한)은 슬러그 고유 제약 조건과 함께 유스케이스에서 검증합니다.
 */
@Entity
@Table(name = "blogs", schema = PublishingSchema.NAME)
@NamedQuery(
    name = "Blog.findForAdmin",
    query = "select b from Blog b where lower(b.slug) like ?1 or lower(b.title) like ?1 " +
        "order by b.createdAt desc, b.id desc limit ?2 offset ?3",
)
@NamedQuery(
    name = "Blog.countForAdmin",
    query = "select count(b) from Blog b where lower(b.slug) like ?1 or lower(b.title) like ?1",
)
class Blog private constructor(
    id: UUID,
    ownerId: UUID,
    slug: String,
    title: String,
    description: String?,
) : AuditableEntity() {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    /** 회원의 계정 ID이며, 출판 컨텍스트가 회원에 대해 보관하는 유일한 식별자입니다. */
    @Column(name = "owner_id", nullable = false, updatable = false)
    val ownerId: UUID = ownerId

    @Column(name = "slug", nullable = false, updatable = false, unique = true, length = SLUG_MAX_LENGTH)
    val slug: String = slug

    @Column(name = "title", nullable = false, length = TITLE_MAX_LENGTH)
    var title: String = title
        protected set

    @Column(name = "description", length = DESCRIPTION_MAX_LENGTH)
    var description: String? = description
        protected set

    fun isOwnedBy(accountId: UUID): Boolean = ownerId == accountId

    /** 소유자는 블로그 제목과 소개글만 변경할 수 있습니다. */
    fun changeSettings(title: String, description: String?) {
        this.title = normalizeTitle(title)
        this.description = normalizeDescription(description)
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is Blog && id == other.id)

    override fun hashCode(): Int = id.hashCode()

    companion object {

        const val MAX_PER_OWNER = 3
        const val SLUG_MIN_LENGTH = 3
        const val SLUG_MAX_LENGTH = 30
        const val TITLE_MAX_LENGTH = 50
        const val DESCRIPTION_MAX_LENGTH = 300

        /** 게시글 슬러그와 달리 블로그 주소는 직접 입력받으므로 영문 소문자와 숫자만 허용합니다. */
        private val SLUG = Regex("^[a-z0-9]+(-[a-z0-9]+)*$")

        /**
         * 회원이 사용할 수 없는 예약 슬러그 목록입니다.
         * 플랫폼 공식 계정이나 시스템 경로로 오인될 수 있는 단어들을 포함합니다.
         */
        val RESERVED_SLUGS: Set<String> = setOf(
            // 운영 및 공식 계정 관련 예약어입니다.
            "admin", "administrator", "root", "system", "staff", "official", "team", "moderator",
            "notice", "notices", "announcement", "announcements", "news", "event", "events",
            "support", "help", "faq", "contact", "security", "abuse", "report", "feedback",
            // 서비스 경로 및 계정 기능 관련 예약어입니다.
            "api", "www", "app", "auth", "login", "logout", "signin", "signup", "register",
            "account", "settings", "me", "profile", "dashboard", "search", "explore", "home",
            "about", "terms", "privacy", "policy", "status", "blog", "blogs", "post", "posts",
            "mail", "email", "static", "assets", "cdn", "media",
            // 시스템 예약 값처럼 보이는 단어입니다.
            "null", "undefined", "anonymous",
        )

        /** 플랫폼 이름이 포함된 모든 주소를 예약어로 처리하기 위한 기준 문자열입니다. */
        private const val PLATFORM_NAME = "contentria"

        fun isReserved(slug: String): Boolean = slug in RESERVED_SLUGS || PLATFORM_NAME in slug

        fun create(
            ownerId: UUID,
            slug: String,
            title: String,
            description: String? = null,
            allowReservedSlug: Boolean = false,
        ): Blog =
            Blog(
                id = Ids.newId(),
                ownerId = ownerId,
                slug = normalizeSlug(slug, allowReserved = allowReservedSlug),
                title = normalizeTitle(title),
                description = normalizeDescription(description),
            )

        /** 유스케이스에서 슬러그 중복 여부를 확인하기 전에 적용하는 것과 동일한 정규화 로직입니다. */
        fun normalizeSlug(raw: String, allowReserved: Boolean = false): String {
            val slug = raw.trim().lowercase(Locale.ROOT)
            if (slug.length !in SLUG_MIN_LENGTH..SLUG_MAX_LENGTH || !SLUG.matches(slug)) throw BlogException.InvalidSlug(raw)
            if (!allowReserved && isReserved(slug)) throw BlogException.ReservedSlug(slug)
            return slug
        }

        private fun normalizeTitle(raw: String): String {
            val title = raw.trim()
            if (title.length !in 1..TITLE_MAX_LENGTH) throw BlogException.InvalidTitle()
            return title
        }

        /** 값이 없거나 공백뿐인 경우 모두 null로 정규화합니다. */
        private fun normalizeDescription(raw: String?): String? {
            val description = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            if (description.length > DESCRIPTION_MAX_LENGTH) throw BlogException.InvalidDescription(description.length)
            return description
        }
    }
}
