package com.contentria.coffeechat.adapter.provided.web

import com.contentria.coffeechat.adapter.required.realtime.CoffeeChatSseBroker
import com.contentria.coffeechat.api.CoffeeChatSessionSummary
import com.contentria.coffeechat.application.provided.CoffeeChatMessagePage
import com.contentria.coffeechat.application.provided.CoffeeChatMessageView
import com.contentria.coffeechat.application.provided.GetCoffeeChatMessagesQuery
import com.contentria.coffeechat.application.provided.GetCoffeeChatUnreadCountQuery
import com.contentria.coffeechat.application.provided.ManageCoffeeChatSessionUseCase
import com.contentria.coffeechat.application.provided.RequestCoffeeChatCommand
import com.contentria.coffeechat.application.provided.RequestCoffeeChatUseCase
import com.contentria.coffeechat.application.provided.SendCoffeeChatMessageUseCase
import jakarta.servlet.http.HttpServletResponse
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import java.util.UUID

/** 커피챗 신청, 상태 전이, 메시지 송수신, 실시간 SSE 구독을 처리하는 컨트롤러입니다. */
@RestController
class CoffeeChatSessionController(
    private val requestUseCase: RequestCoffeeChatUseCase,
    private val manageSession: ManageCoffeeChatSessionUseCase,
    private val unreadCountQuery: GetCoffeeChatUnreadCountQuery,
    private val messagesQuery: GetCoffeeChatMessagesQuery,
    private val sendMessage: SendCoffeeChatMessageUseCase,
    private val sseBroker: CoffeeChatSseBroker,
) {

    @PostMapping("/blogs/{blogSlug}/coffee-chats")
    @ResponseStatus(HttpStatus.CREATED)
    fun request(
        @AuthenticationPrincipal accountId: UUID,
        @PathVariable blogSlug: String,
        @Valid @RequestBody request: RequestCoffeeChatBody,
    ): CoffeeChatSessionSummary =
        requestUseCase.request(
            RequestCoffeeChatCommand(
                requesterId = accountId,
                blogSlug = blogSlug,
                originPostId = request.originPostId,
                applicationMessage = request.applicationMessage,
            ),
        )

    @GetMapping("/me/coffee-chats/unread-count")
    fun unreadCount(@AuthenticationPrincipal accountId: UUID): CoffeeChatUnreadCountResponse =
        CoffeeChatUnreadCountResponse(unreadCountQuery.unreadCount(accountId))

    @PostMapping("/me/coffee-chats/{sessionId}/accept")
    fun accept(
        @AuthenticationPrincipal accountId: UUID,
        @PathVariable sessionId: UUID,
    ): CoffeeChatSessionSummary = manageSession.accept(accountId, sessionId)

    @PostMapping("/me/coffee-chats/{sessionId}/decline")
    fun decline(
        @AuthenticationPrincipal accountId: UUID,
        @PathVariable sessionId: UUID,
        @Valid @RequestBody(required = false) body: DeclineCoffeeChatBody?,
    ): CoffeeChatSessionSummary = manageSession.decline(accountId, sessionId, body?.reason)

    @PostMapping("/me/coffee-chats/{sessionId}/cancel")
    fun cancel(
        @AuthenticationPrincipal accountId: UUID,
        @PathVariable sessionId: UUID,
    ): CoffeeChatSessionSummary = manageSession.cancel(accountId, sessionId)

    @PostMapping("/me/coffee-chats/{sessionId}/complete")
    fun complete(
        @AuthenticationPrincipal accountId: UUID,
        @PathVariable sessionId: UUID,
    ): CoffeeChatSessionSummary = manageSession.complete(accountId, sessionId)

    @PostMapping("/me/coffee-chats/{sessionId}/read")
    fun markRead(
        @AuthenticationPrincipal accountId: UUID,
        @PathVariable sessionId: UUID,
    ): ResponseEntity<Void> {
        manageSession.markRead(accountId, sessionId)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/me/coffee-chats/{sessionId}/messages")
    fun messages(
        @AuthenticationPrincipal accountId: UUID,
        @PathVariable sessionId: UUID,
        @RequestParam(required = false) cursor: String?,
    ): CoffeeChatMessagePage = messagesQuery.page(accountId, sessionId, cursor)

    @PostMapping("/me/coffee-chats/{sessionId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    fun sendMessage(
        @AuthenticationPrincipal accountId: UUID,
        @PathVariable sessionId: UUID,
        @Valid @RequestBody body: SendCoffeeChatMessageBody,
    ): CoffeeChatMessageView = sendMessage.send(accountId, sessionId, body.body)

    @GetMapping("/me/coffee-chats/stream", produces = [MediaType.TEXT_EVENT_STREAM_VALUE])
    fun stream(
        @AuthenticationPrincipal accountId: UUID,
        response: HttpServletResponse,
    ): SseEmitter {
        // 리버스 프록시 버퍼링으로 인해 실시간 이벤트가 지연되지 않도록 명시합니다.
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-cache, no-transform")
        response.setHeader("X-Accel-Buffering", "no")
        return sseBroker.subscribe(accountId)
    }
}

data class RequestCoffeeChatBody(
    val originPostId: UUID? = null,
    @field:NotBlank
    @field:Size(min = 10, max = 1000)
    val applicationMessage: String = "",
)

data class DeclineCoffeeChatBody(
    @field:Size(max = 300)
    val reason: String? = null,
)

data class SendCoffeeChatMessageBody(
    @field:NotBlank
    @field:Size(min = 1, max = 2000)
    val body: String = "",
)

data class CoffeeChatUnreadCountResponse(val count: Long)
