package com.contentria.notification.infra.client

import com.contentria.interaction.api.GetSubscribersQuery
import org.springframework.stereotype.Component
import java.util.UUID

/**
 * notification 컨텍스트에서 interaction 컨텍스트를 참조하는 유일한 변환 계층입니다
 * (docs/contexts/notification/02-implementation.md, 다른 컨텍스트 호출).
 * 향후 interaction이 별도 서비스로 분리되더라도 이 클래스만 네트워크 호출로 변경됩니다.
 */
@Component
class InteractionClient(private val subscribers: GetSubscribersQuery) {

    /** 현재 시점에 [blogId]를 구독 중인 모든 회원 ID를 페이지 단위로 순회해 수집합니다. */
    fun subscribersOf(blogId: UUID): List<UUID> {
        val all = mutableListOf<UUID>()
        var after: UUID? = null
        while (true) {
            val page = subscribers.subscriberIds(blogId, after)
            all += page
            if (page.size < GetSubscribersQuery.PAGE_SIZE) return all
            after = page.last()
        }
    }
}
