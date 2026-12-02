package com.contentria.app.api.composition.coffeechat

import com.contentria.coffeechat.api.CoffeeChatListFilter
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import java.util.UUID

/** 로그인한 회원의 커피챗 대화함 목록 및 단건 상세 조합 조회를 제공하는 진입점 컨트롤러입니다. */
@RestController
@RequestMapping("/me/coffee-chats")
class CoffeeChatCompositionController(
    private val composition: CoffeeChatComposition,
) {

    @GetMapping
    fun list(
        @AuthenticationPrincipal accountId: UUID,
        @RequestParam(defaultValue = "ALL") filter: CoffeeChatListFilter,
        @RequestParam(required = false) cursor: String?,
    ): MyCoffeeChatPageView = composition.list(accountId, filter, cursor)

    @GetMapping("/{sessionId}")
    fun get(
        @AuthenticationPrincipal accountId: UUID,
        @PathVariable sessionId: UUID,
    ): ResponseEntity<Any> {
        val item = composition.get(accountId, sessionId)
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(CompositionError("COFFEE_CHAT_NOT_FOUND", "Coffee chat session was not found."))
        return ResponseEntity.ok(item)
    }

    @ExceptionHandler(RuntimeException::class)
    fun handleRuntime(ex: RuntimeException): ResponseEntity<CompositionError> =
        if (ex.javaClass.simpleName == "InvalidCursor") {
            ResponseEntity.badRequest().body(CompositionError("INVALID_CURSOR", "The cursor is not valid."))
        } else {
            throw ex
        }

    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun handleTypeMismatch(): ResponseEntity<CompositionError> =
        ResponseEntity.badRequest().body(CompositionError("INVALID_REQUEST", "The request is not valid."))

    data class CompositionError(val code: String, val message: String)
}
