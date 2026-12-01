package com.contentria.member.application.service

import com.contentria.member.application.provided.MailSendAction
import com.contentria.member.application.provided.MemberUseCaseException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class MailRateLimitServiceTest {

    private class MutableClock(var now: Instant = Instant.parse("2026-12-01T12:00:00Z")) : Clock() {
        override fun getZone(): ZoneId = ZoneId.of("UTC")
        override fun withZone(zone: ZoneId): Clock = this
        override fun instant(): Instant = now
        fun advance(duration: Duration) { now = now.plus(duration) }
    }

    private val clock = MutableClock()
    private val service = MailRateLimitService(
        MailRateLimitPolicy(
            enabled = true,
            cooldown = Duration.ofSeconds(60),
            maxPerRecipientPerHour = 5,
            maxPerIpPerMinute = 5,
            maxPerIpPerHour = 20,
        ),
        clock,
    )

    @Test
    @DisplayName("동일 작업·이메일로 60초 이내에 재요청하면 남은 대기 초와 함께 거부되고, 60초 경과 또는 잠금 해제 후에는 통과한다")
    fun `enforces 60s cooldown and unlocks after 60s or clearCooldown`() {
        service.checkAndRecord(MailSendAction.LOGIN_CODE, "User@Contentria.com", "203.0.113.10")

        clock.advance(Duration.ofSeconds(15))
        assertThatThrownBy {
            service.checkAndRecord(MailSendAction.LOGIN_CODE, "user@contentria.com", "203.0.113.11")
        }
            .isInstanceOf(MemberUseCaseException.MailRateLimited::class.java)
            .extracting("retryAfterSeconds")
            .isEqualTo(45L)

        clock.advance(Duration.ofSeconds(45))
        service.checkAndRecord(MailSendAction.LOGIN_CODE, "user@contentria.com", "203.0.113.12")

        // 5회 오입력 잠금 시 clearCooldown 호출로 60초 미만이어도 즉시 재발송 허용
        service.clearCooldown(MailSendAction.LOGIN_CODE, "user@contentria.com")
        service.checkAndRecord(MailSendAction.LOGIN_CODE, "user@contentria.com", "203.0.113.13")
    }

    @Test
    @DisplayName("동일 수신자 이메일은 발송 종류를 섞더라도 1시간에 최대 5회까지만 허용된다")
    fun `enforces recipient hourly cap across mail actions`() {
        repeat(5) { idx ->
            val action = if (idx % 2 == 0) MailSendAction.LOGIN_CODE else MailSendAction.PASSWORD_RESET_LINK
            service.checkAndRecord(action, "victim@contentria.com", "203.0.113.${idx + 1}")
            clock.advance(Duration.ofSeconds(61))
        }

        assertThatThrownBy {
            service.checkAndRecord(MailSendAction.SIGN_UP_CODE, "victim@contentria.com", "203.0.113.99")
        }
            .isInstanceOf(MemberUseCaseException.MailRateLimited::class.java)
            .satisfies({ ex ->
                assertThat((ex as MemberUseCaseException.MailRateLimited).retryAfterSeconds).isGreaterThan(3000L)
            })

        clock.advance(Duration.ofHours(1))
        service.checkAndRecord(MailSendAction.SIGN_UP_CODE, "victim@contentria.com", "203.0.113.99")
    }

    @Test
    @DisplayName("동일 IP에서 주소를 바꿔 가며 요청하더라도 1분당 5회를 초과하면 차단된다")
    fun `enforces client ip per-minute burst limit`() {
        val attackerIp = "198.51.100.42"
        repeat(5) { idx ->
            service.checkAndRecord(MailSendAction.SIGN_UP_CODE, "target-$idx@contentria.com", attackerIp)
        }

        assertThatThrownBy {
            service.checkAndRecord(MailSendAction.SIGN_UP_CODE, "target-6@contentria.com", attackerIp)
        }
            .isInstanceOf(MemberUseCaseException.MailRateLimited::class.java)
            .extracting("retryAfterSeconds")
            .isEqualTo(60L)
    }
}
