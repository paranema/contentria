package com.contentria.coffeechat.adapter.provided.scheduling

import com.contentria.coffeechat.application.provided.ExpirePendingCoffeeChatsUseCase
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

/**
 * 7일간 응답하지 않은 `PENDING` 커피챗 신청을 매시 정각마다 만료(`EXPIRED`) 처리합니다.
 * 멱등한 단일 UPDATE 쿼리로 동작하므로 다중 레플리카 환경에서도 별도의 분산 잠금이 필요하지 않습니다.
 */
@Component
class CoffeeChatExpirationSchedule(
    private val expirePending: ExpirePendingCoffeeChatsUseCase,
) {

    private val log = LoggerFactory.getLogger(javaClass)

    @Scheduled(cron = "0 11 * * * *", zone = "Asia/Seoul")
    fun expireOverdueRequests() {
        val expired = expirePending.expireOverdue()
        if (expired > 0) {
            log.info("Expired {} overdue coffee chat requests", expired)
        }
    }
}
