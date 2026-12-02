package com.contentria.coffeechat.adapter.required.interaction

import com.contentria.coffeechat.application.required.CoffeeChatSubscriptionPort
import com.contentria.interaction.api.IsSubscribedQuery
import org.springframework.stereotype.Component
import java.util.UUID

/** 상호작용 컨텍스트의 구독 조회 포트를 커피챗 도메인 포트로 번역합니다. */
@Component
class InteractionCoffeeChatSubscriptionAdapter(
    private val subscriptions: IsSubscribedQuery,
) : CoffeeChatSubscriptionPort {

    override fun isSubscribed(subscriberId: UUID, blogId: UUID): Boolean =
        subscriptions.isSubscribed(subscriberId, blogId)
}
