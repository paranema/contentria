package com.contentria.analytics.application.visit

import com.contentria.analytics.domain.visit.PlatformPageKey
import com.contentria.analytics.domain.visit.Visit
import com.contentria.analytics.domain.visit.VisitRepository
import com.contentria.analytics.infra.client.PublishingClient
import com.contentria.analytics.infra.persistence.PlatformVisitSql
import com.contentria.shared.id.Ids
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/**
 * 독자의 방문을 검증하고 기록합니다.
 * 트랜잭션을 시작하기 전에 출판 컨텍스트를 먼저 조회하며, 집계 제외 사유에 해당하면 별도 오류 없이 조용히 무시합니다.
 */
@Service
class VisitRecorder(
    private val visits: VisitRepository,
    private val platformVisits: PlatformVisitSql,
    private val publishing: PublishingClient,
    private val keys: VisitorKeys,
    private val transactions: TransactionTemplate,
    private val clock: Clock,
) {

    /** 방문을 기록하고 실제 집계 여부를 반환합니다. */
    fun record(command: RecordVisitCommand): Boolean {
        // 흐름 1의 1번: 존재하는 블로그인지 확인합니다.
        val blog = publishing.blog(command.blogId) ?: return false
        // 흐름 1의 2번: 게시글 방문인 경우 해당 블로그의 공개 게시글인지 확인합니다.
        if (command.postId != null && publishing.publicPost(command.postId)?.blogId != blog.blogId) return false
        // 흐름 1의 3번: 블로그 소유자 본인의 방문은 집계에서 제외합니다.
        if (command.viewerId == blog.ownerId) return false

        val now = clock.instant()
        val visitorKey = keys.of(LocalDate.ofInstant(now, SEOUL), command.ip, command.userAgent)
        return transactions.execute {
            // 흐름 1의 4번: 중복 방문 여부를 확인합니다. 동시 요청이 모두 통과할 수 있으나 정확한 원장이 아닌 추정치로 취급합니다.
            val since = now.minus(DEDUP_WINDOW)
            val seen = if (command.postId == null) {
                visits.existsByBlogIdAndPostIdIsNullAndVisitorKeyAndVisitedAtAfter(blog.blogId, visitorKey, since)
            } else {
                visits.existsByBlogIdAndPostIdAndVisitorKeyAndVisitedAtAfter(blog.blogId, command.postId, visitorKey, since)
            }
            // 흐름 1의 5번: 중복이 아닌 경우에만 방문을 기록합니다.
            if (!seen) visits.save(Visit.record(blog.blogId, command.postId, visitorKey, command.referrer, now))
            !seen
        }!!
    }

    /** 홈·큐레이션·채용 등 플랫폼 주요 메뉴 방문을 기록하고 집계 여부를 반환합니다. */
    fun recordPlatform(command: RecordPlatformVisitCommand): Boolean {
        val page = PlatformPageKey.fromKey(command.pageKey) ?: return false
        val now = clock.instant()
        val visitorKey = keys.of(LocalDate.ofInstant(now, SEOUL), command.ip, command.userAgent)
        return transactions.execute {
            val since = now.minus(DEDUP_WINDOW)
            val seen = platformVisits.existsRecent(page.key, visitorKey, since)
            if (!seen) {
                platformVisits.insert(
                    id = Ids.newId(),
                    pageKey = page.key,
                    visitorKey = visitorKey,
                    referrerHost = Visit.hostOf(command.referrer),
                    visitedAt = now,
                )
            }
            !seen
        }!!
    }

    companion object {
        /** 중복 방문 제외 시간 창입니다 (01-rules, 처음 정하는 값). */
        val DEDUP_WINDOW: Duration = Duration.ofMinutes(30)

        /** 날짜 기준 시간대인 한국 표준시입니다 (01-rules, 처음 정하는 값). */
        val SEOUL: ZoneId = ZoneId.of("Asia/Seoul")
    }
}

/** 방문 기록 요청 명령입니다. [viewerId]는 로그인한 독자 ID(비로그인 시 null)이며, [ip]와 [userAgent]는 이 명령 외부로 노출되지 않습니다. */
data class RecordVisitCommand(
    val blogId: UUID,
    val postId: UUID?,
    val viewerId: UUID?,
    val ip: String,
    val userAgent: String?,
    val referrer: String?,
)

/** 홈·큐레이션·채용 등 플랫폼 주요 메뉴 방문 기록 요청 명령입니다. */
data class RecordPlatformVisitCommand(
    val pageKey: String,
    val ip: String,
    val userAgent: String?,
    val referrer: String?,
)
