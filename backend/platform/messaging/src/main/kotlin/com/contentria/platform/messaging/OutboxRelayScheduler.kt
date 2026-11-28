package com.contentria.platform.messaging

import org.springframework.scheduling.annotation.Scheduled
import java.time.Clock
import java.time.Duration

/** 이벤트를 발행하는 컨텍스트를 호스팅하는 프로세스(현재 `apps/api`)에서 아웃박스 릴레이와 정리를 주기적으로 실행합니다. */
class OutboxRelayScheduler(private val relay: OutboxRelay, private val clock: Clock) {

    @Scheduled(fixedDelayString = "\${contentria.messaging.relay.interval:1s}")
    fun relay() {
        relay.relayOnce()
    }

    @Scheduled(cron = "0 17 * * * *")
    fun purge() {
        relay.purge(clock.instant().minus(RETENTION))
    }

    private companion object {
        /** 발송 이력을 추적할 수 있을 만큼의 보관 기간이며, 이후 원본 메시지는 Kafka 토픽 자체 보관 정책을 따릅니다. */
        val RETENTION: Duration = Duration.ofDays(7)
    }
}
