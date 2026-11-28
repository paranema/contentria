package com.contentria.notification.presentation.scheduling

import com.contentria.notification.application.NotificationRetention
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

/** 매일 한산한 시각에 만료된 알림을 정리하며, 여러 인스턴스에서 실행되어도 멱등하게 동작합니다. */
@Component
class NotificationRetentionSchedule(private val retention: NotificationRetention) {

    @Scheduled(cron = "0 41 4 * * *", zone = "Asia/Seoul")
    fun removeExpired() {
        retention.removeExpired()
    }
}
