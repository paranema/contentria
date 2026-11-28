package com.contentria.notification.application

import com.contentria.notification.infra.persistence.NotificationWriter
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Duration

/** 읽음 여부와 무관하게 생성 후 90일이 지난 만료 알림을 정리합니다 (01-rules, 처음 정하는 값). */
@Service
class NotificationRetention(
    private val writer: NotificationWriter,
    private val clock: Clock,
) {

    /** 만료된 알림을 삭제하고 삭제된 건수를 반환하며, 중복 실행되거나 여러 인스턴스에서 동시에 실행되어도 안전합니다. */
    @Transactional
    fun removeExpired(): Int = writer.deleteMadeBefore(clock.instant().minus(PERIOD))

    companion object {
        val PERIOD: Duration = Duration.ofDays(90)
    }
}
