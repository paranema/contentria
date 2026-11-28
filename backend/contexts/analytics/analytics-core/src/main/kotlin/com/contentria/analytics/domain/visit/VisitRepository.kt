package com.contentria.analytics.domain.visit

import org.springframework.data.repository.Repository
import java.time.Instant
import java.util.UUID

/**
 * 계층형 구조에 따라 도메인 계층에 두는 Spring Data 마커 리포지토리입니다 (docs/architecture/02-context-architecture.md, 리포지토리).
 * 여기에 선언된 메서드만 노출됩니다.
 */
interface VisitRepository : Repository<Visit, UUID> {
    fun save(visit: Visit): Visit

    /** 게시글 방문과 블로그 홈 방문 각각의 중복 여부를 확인합니다 (01-rules, 흐름 1의 4번). null인 postId는 전체가 아닌 블로그 홈을 의미하므로 쿼리를 분리합니다. */
    fun existsByBlogIdAndPostIdAndVisitorKeyAndVisitedAtAfter(blogId: UUID, postId: UUID, visitorKey: String, after: Instant): Boolean
    fun existsByBlogIdAndPostIdIsNullAndVisitorKeyAndVisitedAtAfter(blogId: UUID, visitorKey: String, after: Instant): Boolean
}
