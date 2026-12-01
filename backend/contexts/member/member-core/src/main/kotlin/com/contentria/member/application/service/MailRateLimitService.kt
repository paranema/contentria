package com.contentria.member.application.service

import com.contentria.member.application.provided.CheckMailRateLimitUseCase
import com.contentria.member.application.provided.MailSendAction
import com.contentria.member.application.provided.MemberUseCaseException
import com.contentria.member.domain.account.EmailAddresses
import org.springframework.stereotype.Service
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.ceil

/**
 * 인증 코드 및 비밀번호 링크 발송 요청에 대해 수신자·IP 기반 슬라이딩 윈도우 속도 제한을 집행합니다.
 *
 * - 수신자 쿨다운([MailRateLimitPolicy.cooldown]): 동일 작업·동일 이메일에 대한 연속 재발송을 제한합니다.
 * - 수신자 시간당 한도([MailRateLimitPolicy.maxPerRecipientPerHour]): 모든 발송 작업을 합산해 특정 이메일 폭탄을 차단합니다.
 * - 요청자 IP 한도([MailRateLimitPolicy.maxPerIpPerMinute], [MailRateLimitPolicy.maxPerIpPerHour]): 주소를 바꿔 가며 보내는 대량 호출을 차단합니다.
 */
@Service
class MailRateLimitService(
    private val policy: MailRateLimitPolicy,
    private val clock: Clock,
) : CheckMailRateLimitUseCase {

    private val cooldownUntilByActionRecipient = ConcurrentHashMap<String, Instant>()
    private val recipientHourlyHistory = ConcurrentHashMap<String, ArrayDeque<Instant>>()
    private val ipHistory = ConcurrentHashMap<String, ArrayDeque<Instant>>()
    private val opCounter = AtomicInteger(0)

    override fun checkAndRecord(action: MailSendAction, recipientEmail: String, clientIp: String?) {
        if (!policy.enabled) return

        val now = clock.instant()
        maybeSweepExpired(now)

        val normalizedEmail = EmailAddresses.normalize(recipientEmail)
        val normalizedIp = clientIp?.trim()?.takeIf { it.isNotEmpty() }
        val cooldownKey = "${action.name}:$normalizedEmail"

        // 모든 조건을 먼저 검사해 가장 긴 대기 시간(초)을 산출한 뒤 통과했을 때만 이력을 기록합니다.
        var retryAfterSeconds = 0L

        if (normalizedIp != null) {
            val ipWait = checkIpWaitSeconds(normalizedIp, now)
            if (ipWait > retryAfterSeconds) retryAfterSeconds = ipWait
        }

        val cooldownWait = checkCooldownWaitSeconds(cooldownKey, now)
        if (cooldownWait > retryAfterSeconds) retryAfterSeconds = cooldownWait

        val recipientHourWait = checkRecipientHourWaitSeconds(normalizedEmail, now)
        if (recipientHourWait > retryAfterSeconds) retryAfterSeconds = recipientHourWait

        if (retryAfterSeconds > 0L) {
            throw MemberUseCaseException.MailRateLimited(retryAfterSeconds)
        }

        if (!policy.cooldown.isZero && !policy.cooldown.isNegative) {
            cooldownUntilByActionRecipient[cooldownKey] = now.plus(policy.cooldown)
        }
        recordTimestamp(recipientHourlyHistory, normalizedEmail, now, ONE_HOUR)
        if (normalizedIp != null) {
            recordTimestamp(ipHistory, normalizedIp, now, ONE_HOUR)
        }
    }

    override fun clearCooldown(action: MailSendAction, recipientEmail: String) {
        val normalizedEmail = runCatching { EmailAddresses.normalize(recipientEmail) }.getOrNull() ?: return
        cooldownUntilByActionRecipient.remove("${action.name}:$normalizedEmail")
    }

    private fun checkCooldownWaitSeconds(cooldownKey: String, now: Instant): Long {
        val until = cooldownUntilByActionRecipient[cooldownKey] ?: return 0L
        if (!now.isBefore(until)) {
            cooldownUntilByActionRecipient.remove(cooldownKey, until)
            return 0L
        }
        return secondsUntil(now, until)
    }

    private fun checkRecipientHourWaitSeconds(email: String, now: Instant): Long {
        if (policy.maxPerRecipientPerHour <= 0) return 0L
        val deque = recipientHourlyHistory[email] ?: return 0L
        synchronized(deque) {
            pruneOlderThan(deque, now.minus(ONE_HOUR))
            if (deque.size < policy.maxPerRecipientPerHour) return 0L
            return secondsUntil(now, deque.first().plus(ONE_HOUR))
        }
    }

    private fun checkIpWaitSeconds(ip: String, now: Instant): Long {
        val deque = ipHistory[ip] ?: return 0L
        synchronized(deque) {
            pruneOlderThan(deque, now.minus(ONE_HOUR))
            var wait = 0L
            if (policy.maxPerIpPerHour > 0 && deque.size >= policy.maxPerIpPerHour) {
                wait = maxOf(wait, secondsUntil(now, deque.first().plus(ONE_HOUR)))
            }
            if (policy.maxPerIpPerMinute > 0) {
                val minuteCutoff = now.minus(ONE_MINUTE)
                val recentMinute = deque.filter { !it.isBefore(minuteCutoff) }
                if (recentMinute.size >= policy.maxPerIpPerMinute) {
                    wait = maxOf(wait, secondsUntil(now, recentMinute.first().plus(ONE_MINUTE)))
                }
            }
            return wait
        }
    }

    private fun recordTimestamp(
        store: ConcurrentHashMap<String, ArrayDeque<Instant>>,
        key: String,
        now: Instant,
        retention: Duration,
    ) {
        val deque = store.computeIfAbsent(key) { ArrayDeque() }
        synchronized(deque) {
            pruneOlderThan(deque, now.minus(retention))
            deque.addLast(now)
        }
    }

    private fun pruneOlderThan(deque: ArrayDeque<Instant>, cutoff: Instant) {
        while (deque.isNotEmpty() && deque.first().isBefore(cutoff)) {
            deque.removeFirst()
        }
    }

    private fun maybeSweepExpired(now: Instant) {
        val count = opCounter.incrementAndGet()
        if (count % SWEEP_INTERVAL != 0 &&
            cooldownUntilByActionRecipient.size < MAX_TRACKED_KEYS &&
            recipientHourlyHistory.size < MAX_TRACKED_KEYS &&
            ipHistory.size < MAX_TRACKED_KEYS
        ) {
            return
        }

        cooldownUntilByActionRecipient.entries.removeIf { !now.isBefore(it.value) }
        val hourCutoff = now.minus(ONE_HOUR)
        sweepHistoryMap(recipientHourlyHistory, hourCutoff)
        sweepHistoryMap(ipHistory, hourCutoff)
    }

    private fun sweepHistoryMap(store: ConcurrentHashMap<String, ArrayDeque<Instant>>, cutoff: Instant) {
        val iterator = store.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            val empty = synchronized(entry.value) {
                pruneOlderThan(entry.value, cutoff)
                entry.value.isEmpty()
            }
            if (empty) iterator.remove()
        }
    }

    private fun secondsUntil(now: Instant, unlockAt: Instant): Long {
        val millis = Duration.between(now, unlockAt).toMillis()
        if (millis <= 0L) return 1L
        return maxOf(1L, ceil(millis / 1000.0).toLong())
    }

    private companion object {
        val ONE_MINUTE: Duration = Duration.ofMinutes(1)
        val ONE_HOUR: Duration = Duration.ofHours(1)
        const val SWEEP_INTERVAL = 256
        const val MAX_TRACKED_KEYS = 4_096
    }
}

data class MailRateLimitPolicy(
    val enabled: Boolean = true,
    val cooldown: Duration = Duration.ofSeconds(60),
    val maxPerRecipientPerHour: Int = 5,
    val maxPerIpPerMinute: Int = 5,
    val maxPerIpPerHour: Int = 20,
)
