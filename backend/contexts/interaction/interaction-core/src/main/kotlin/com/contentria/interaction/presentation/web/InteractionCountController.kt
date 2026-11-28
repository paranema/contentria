package com.contentria.interaction.presentation.web

import com.contentria.interaction.api.GetInteractionCountsQuery
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/**
 * 누구나 볼 수 있는 좋아요·댓글·구독자 수를 ID 묶음 단위로 조회하는 컨트롤러입니다 (01-rules, 공개 범위).
 * 비로그인 독자에게도 호스트 보안 필터 체인에서 `GET /interactions/counts`를 허용합니다.
 */
@RestController
class InteractionCountController(private val counts: GetInteractionCountsQuery) {

    @GetMapping("/interactions/counts")
    fun counts(
        @RequestParam(required = false, defaultValue = "") postIds: Set<UUID>,
        @RequestParam(required = false, defaultValue = "") blogIds: Set<UUID>,
    ): InteractionCounts = InteractionCounts(
        likes = counts.likeCounts(postIds.limited()),
        comments = counts.commentCounts(postIds),
        subscribers = counts.subscriberCounts(blogIds.limited()),
    )
}

data class InteractionCounts(val likes: Map<UUID, Long>, val comments: Map<UUID, Long>, val subscribers: Map<UUID, Long>)

/** 한 번의 목록 요청에서 조회할 수 있는 최대 ID 개수입니다. */
internal const val MAX_IDS = 100

internal fun Set<UUID>.limited(): Set<UUID> {
    if (size > MAX_IDS) throw TooManyIds()
    return this
}

class TooManyIds : RuntimeException("At most $MAX_IDS ids per request")
