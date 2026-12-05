package com.contentria.notification.presentation.web

import com.contentria.notification.application.NotificationException
import com.contentria.notification.application.PushTokenService
import com.contentria.notification.domain.push.PushPlatform
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** 모바일 앱의 Expo Push Token 등록 및 해제를 처리하는 컨트롤러입니다. */
@RestController
@RequestMapping("/me/notifications/push-tokens")
class PushTokenController(
    private val pushTokens: PushTokenService,
) {

    @PutMapping
    fun register(
        @AuthenticationPrincipal accountId: UUID,
        @RequestBody request: RegisterPushTokenRequest,
    ): ResponseEntity<Void> {
        val platform = request.platform ?: throw NotificationException.InvalidPushToken()
        pushTokens.register(accountId, request.token, platform)
        return ResponseEntity.noContent().build()
    }

    @DeleteMapping
    fun unregister(
        @AuthenticationPrincipal accountId: UUID,
        @RequestParam token: String,
    ): ResponseEntity<Void> {
        pushTokens.unregister(accountId, token)
        return ResponseEntity.noContent().build()
    }
}

data class RegisterPushTokenRequest(
    val token: String = "",
    val platform: PushPlatform? = null,
)
