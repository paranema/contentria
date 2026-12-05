package com.contentria.notification.application

import com.contentria.notification.domain.push.PushPlatform
import com.contentria.notification.domain.push.PushToken
import com.contentria.notification.domain.push.PushTokenRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

/** 회원의 모바일 Expo Push Token을 등록·갱신·해제하는 서비스입니다. */
@Service
class PushTokenService(
    private val pushTokens: PushTokenRepository,
    private val clock: Clock,
) {

    @Transactional
    fun register(accountId: UUID, rawToken: String, platform: PushPlatform) {
        val token = rawToken.trim()
        if (!PushToken.isValidExpoToken(token)) {
            throw NotificationException.InvalidPushToken()
        }
        val now = clock.instant()
        val existing = pushTokens.findByToken(token)
        if (existing != null) {
            existing.reassign(accountId, platform, now)
        } else {
            pushTokens.save(PushToken.register(accountId, token, platform, now))
        }
    }

    @Transactional
    fun unregister(accountId: UUID, rawToken: String) {
        val token = rawToken.trim()
        if (token.isEmpty()) return
        pushTokens.deleteByAccountIdAndToken(accountId, token)
    }
}
