package com.contentria.analytics.domain.visit

import com.contentria.analytics.domain.AnalyticsSchema
import com.contentria.shared.id.Ids
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.net.URI
import java.time.Instant
import java.util.UUID

/**
 * 독자가 블로그 홈이나 게시글을 열람한 단일 방문 기록입니다 (docs/contexts/analytics/01-rules.md, 흐름 1).
 * 한 번 기록되면 변경되지 않고 90일 후 삭제되며, 집계 대상 여부는 생성 이전에 결정됩니다.
 *
 * IP와 유입 도메인을 제외한 상세 경로는 저장하지 않습니다 (01-rules, IP를 남기지 않는다).
 */
@Entity
@Table(name = "visits", schema = AnalyticsSchema.NAME)
class Visit private constructor(
    id: UUID,
    blogId: UUID,
    postId: UUID?,
    visitorKey: String,
    referrerHost: String?,
    visitedAt: Instant,
) {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    @Column(name = "blog_id", nullable = false, updatable = false)
    val blogId: UUID = blogId

    /** 열람한 게시글 ID이며, 블로그 홈 방문인 경우 null입니다. */
    @Column(name = "post_id", updatable = false)
    val postId: UUID? = postId

    /** 하루 단위로 독자를 식별하는 익명 키입니다. 날짜가 바뀌면 동일 독자도 다른 키를 갖습니다. */
    @Column(name = "visitor_key", nullable = false, updatable = false, length = VISITOR_KEY_LENGTH)
    val visitorKey: String = visitorKey

    @Column(name = "referrer_host", updatable = false, length = HOST_MAX_LENGTH)
    val referrerHost: String? = referrerHost

    @Column(name = "visited_at", nullable = false, updatable = false)
    val visitedAt: Instant = visitedAt

    override fun equals(other: Any?): Boolean =
        this === other || (other is Visit && id == other.id)

    override fun hashCode(): Int = id.hashCode()

    companion object {

        /** 16진수로 인코딩된 HMAC-SHA256 해시 길이입니다. */
        const val VISITOR_KEY_LENGTH = 64
        const val HOST_MAX_LENGTH = 255

        private val VISITOR_KEY = Regex("^[0-9a-f]{$VISITOR_KEY_LENGTH}$")

        /** 방문 기록을 생성합니다 (흐름 1의 5번). [referrer]는 브라우저가 전달한 유입 페이지 주소입니다. */
        fun record(blogId: UUID, postId: UUID?, visitorKey: String, referrer: String?, at: Instant): Visit {
            require(VISITOR_KEY.matches(visitorKey)) { "A visitor key is $VISITOR_KEY_LENGTH lowercase hexadecimal digits" }
            return Visit(Ids.newId(), blogId, postId, visitorKey, hostOf(referrer), at)
        }

        /** 유입 주소에서 경로와 쿼리를 제외한 도메인만 추출하며, 유효한 웹 주소가 아니면 버립니다 (01-rules, 처음 정하는 값). */
        internal fun hostOf(referrer: String?): String? {
            if (referrer.isNullOrBlank()) return null
            val uri = runCatching { URI(referrer.trim()) }.getOrNull() ?: return null
            if (uri.scheme?.lowercase() !in setOf("http", "https")) return null
            return uri.host?.lowercase()?.takeIf { it.isNotEmpty() && it.length <= HOST_MAX_LENGTH }
        }
    }
}
