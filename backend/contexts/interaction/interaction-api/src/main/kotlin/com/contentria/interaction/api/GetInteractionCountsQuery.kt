package com.contentria.interaction.api

import java.util.UUID

/**
 * 화면(글 목록·상세, 블로그 레이아웃)을 구성하는 진입점에 interaction 컨텍스트가 소유한 집계를 제공합니다
 * (docs/strategic/04-context-map.md, 조회 조합). 원격 호출처럼 ID 묶음 단위로 조회하며, 기록이 없는 ID는 0을 반환합니다.
 */
interface GetInteractionCountsQuery {
    fun likeCounts(postIds: Set<UUID>): Map<UUID, Long>

    /** 삭제되어 자리만 남은 댓글을 제외한 댓글과 답글 수를 반환합니다 (01-rules, 공개 범위). */
    fun commentCounts(postIds: Set<UUID>): Map<UUID, Long>

    fun subscriberCounts(blogIds: Set<UUID>): Map<UUID, Long>
}
