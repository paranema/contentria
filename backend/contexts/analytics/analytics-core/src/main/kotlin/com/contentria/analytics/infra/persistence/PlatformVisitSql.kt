package com.contentria.analytics.infra.persistence

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID

/** 플랫폼 주요 메뉴(홈·큐레이션·채용)의 방문 기록 저장 및 중복 확인을 담당합니다. */
@Component
class PlatformVisitSql(jdbc: JdbcTemplate) {

    private val named = NamedParameterJdbcTemplate(jdbc)

    fun existsRecent(pageKey: String, visitorKey: String, since: Instant): Boolean = named.queryForObject(
        """
        SELECT EXISTS (
            SELECT 1 FROM analytics.platform_visits
            WHERE page_key = :pageKey AND visitor_key = :visitorKey AND visited_at > :since
        )
        """.trimIndent(),
        mapOf(
            "pageKey" to pageKey,
            "visitorKey" to visitorKey,
            "since" to Timestamp.from(since),
        ),
        Boolean::class.java,
    ) ?: false

    fun insert(
        id: UUID,
        pageKey: String,
        visitorKey: String,
        referrerHost: String?,
        visitedAt: Instant,
    ) {
        named.update(
            """
            INSERT INTO analytics.platform_visits (id, page_key, visitor_key, referrer_host, visited_at)
            VALUES (:id, :pageKey, :visitorKey, :referrerHost, :visitedAt)
            """.trimIndent(),
            mapOf(
                "id" to id,
                "pageKey" to pageKey,
                "visitorKey" to visitorKey,
                "referrerHost" to referrerHost,
                "visitedAt" to Timestamp.from(visitedAt),
            ),
        )
    }
}
