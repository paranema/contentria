package com.contentria.interaction.api

import java.util.UUID

/**
 * 새 글 알림 대상을 정하기 위해 notification 컨텍스트에 블로그 구독자 ID 목록을 제공합니다
 * (docs/contexts/notification/02-implementation.md, 다른 컨텍스트 호출).
 * 구독자 명단은 외부에 공개하지 않으므로 HTTP로 노출하지 않습니다 (interaction 01-rules).
 */
interface GetSubscribersQuery {

    /**
     * [blogId]의 구독자 ID를 ID 오름차순으로 [after](첫 페이지는 null) 이후부터 최대 [PAGE_SIZE]개까지 반환합니다.
     * 반환 개수가 [PAGE_SIZE]보다 적으면 마지막 페이지입니다.
     */
    fun subscriberIds(blogId: UUID, after: UUID?): List<UUID>

    companion object {
        const val PAGE_SIZE = 1000
    }
}
