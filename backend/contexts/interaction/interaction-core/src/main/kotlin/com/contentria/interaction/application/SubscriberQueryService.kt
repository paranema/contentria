package com.contentria.interaction.application

import com.contentria.interaction.api.GetSubscribersQuery
import com.contentria.interaction.api.IsSubscribedQuery
import com.contentria.interaction.domain.subscription.SubscriptionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/** 타 컨텍스트에 구독자 ID 목록 및 단건 구독 여부를 조회해 제공합니다. */
@Service
class SubscriberQueryService(
    private val subscriptions: SubscriptionRepository,
) : GetSubscribersQuery, IsSubscribedQuery {

    @Transactional(readOnly = true)
    override fun subscriberIds(blogId: UUID, after: UUID?): List<UUID> =
        subscriptions.findSubscriberIds(blogId, after ?: FIRST)

    @Transactional(readOnly = true)
    override fun isSubscribed(subscriberId: UUID, blogId: UUID): Boolean =
        subscriptions.existsBySubscriberIdAndBlogId(subscriberId, blogId)

    private companion object {
        /** PostgreSQL은 UUID를 바이트 순서로 정렬하므로 모든 비트가 0인 UUID가 가장 앞섭니다. */
        val FIRST = UUID(0L, 0L)
    }
}
