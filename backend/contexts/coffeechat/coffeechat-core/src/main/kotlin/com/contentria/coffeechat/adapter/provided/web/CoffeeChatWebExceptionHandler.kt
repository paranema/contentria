package com.contentria.coffeechat.adapter.provided.web

import com.contentria.coffeechat.application.provided.CoffeeChatUseCaseException
import com.contentria.coffeechat.domain.CoffeeChatDomainException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import java.util.UUID

/** 커피챗 컨텍스트 컨트롤러에서 발생한 도메인·유스케이스 예외를 정형화된 HTTP 응답으로 변환합니다. */
@RestControllerAdvice(basePackageClasses = [CoffeeChatSettingController::class])
class CoffeeChatWebExceptionHandler {

    @ExceptionHandler(CoffeeChatUseCaseException::class)
    fun handleUseCase(e: CoffeeChatUseCaseException): ResponseEntity<CoffeeChatErrorResponse> = when (e) {
        is CoffeeChatUseCaseException.AccountNotActive ->
            error(HttpStatus.FORBIDDEN, "ACCOUNT_NOT_ACTIVE", "Active account is required.")
        is CoffeeChatUseCaseException.BlogNotFound ->
            error(HttpStatus.NOT_FOUND, "BLOG_NOT_FOUND", "Blog was not found.")
        is CoffeeChatUseCaseException.NotBlogOwner ->
            error(HttpStatus.FORBIDDEN, "NOT_BLOG_OWNER", "Only the blog owner can manage coffee chat settings.")
        is CoffeeChatUseCaseException.CoffeeChatDisabled ->
            error(HttpStatus.CONFLICT, "COFFEE_CHAT_DISABLED", "Coffee chat is currently disabled for this blog.")
        is CoffeeChatUseCaseException.SubscriptionRequired ->
            error(HttpStatus.FORBIDDEN, "SUBSCRIPTION_REQUIRED", "Only subscribers of this blog can request a coffee chat.")
        is CoffeeChatUseCaseException.InvalidOriginPost ->
            error(HttpStatus.BAD_REQUEST, "INVALID_ORIGIN_POST", "Origin post was not found or is not published in this blog.")
        is CoffeeChatUseCaseException.DuplicateOpenSession ->
            ResponseEntity.status(HttpStatus.CONFLICT).body(
                CoffeeChatErrorResponse(
                    code = "DUPLICATE_OPEN_SESSION",
                    message = "An open coffee chat session already exists with this blog.",
                    existingSessionId = e.existingSessionId,
                ),
            )
        is CoffeeChatUseCaseException.SessionNotFound ->
            error(HttpStatus.NOT_FOUND, "COFFEE_CHAT_NOT_FOUND", "Coffee chat session was not found.")
        is CoffeeChatUseCaseException.InvalidCursor ->
            error(HttpStatus.BAD_REQUEST, "INVALID_CURSOR", "The cursor is not valid.")
    }

    @ExceptionHandler(CoffeeChatDomainException::class)
    fun handleDomain(e: CoffeeChatDomainException): ResponseEntity<CoffeeChatErrorResponse> = when (e) {
        is CoffeeChatDomainException.InvalidIntroLength ->
            error(HttpStatus.BAD_REQUEST, "INVALID_INTRO_LENGTH", "Intro must be at most 500 characters.")
        is CoffeeChatDomainException.SelfApplicationNotAllowed ->
            error(HttpStatus.BAD_REQUEST, "SELF_APPLICATION_NOT_ALLOWED", "Cannot request a coffee chat with yourself.")
        is CoffeeChatDomainException.InvalidApplicationMessage ->
            error(HttpStatus.BAD_REQUEST, "INVALID_APPLICATION_MESSAGE", "Application message must be between 10 and 1,000 characters.")
        is CoffeeChatDomainException.InvalidDeclineReason ->
            error(HttpStatus.BAD_REQUEST, "INVALID_DECLINE_REASON", "Decline reason must be at most 300 characters.")
        is CoffeeChatDomainException.InvalidMessageBody ->
            error(HttpStatus.BAD_REQUEST, "INVALID_MESSAGE_BODY", "Message body must be between 1 and 2,000 characters.")
        is CoffeeChatDomainException.NotParticipant ->
            error(HttpStatus.NOT_FOUND, "COFFEE_CHAT_NOT_FOUND", "Coffee chat session was not found.")
        is CoffeeChatDomainException.OnlyHostAllowed ->
            error(HttpStatus.FORBIDDEN, "ONLY_HOST_ALLOWED", "Only the host can perform this action.")
        is CoffeeChatDomainException.OnlyGuestAllowed ->
            error(HttpStatus.FORBIDDEN, "ONLY_GUEST_ALLOWED", "Only the guest can perform this action.")
        is CoffeeChatDomainException.InvalidSessionState ->
            error(HttpStatus.CONFLICT, "INVALID_SESSION_STATE", e.message ?: "Session state does not allow this action.")
    }

    @ExceptionHandler(
        MethodArgumentNotValidException::class,
        MethodArgumentTypeMismatchException::class,
        HttpMessageNotReadableException::class,
    )
    fun handleValidation(): ResponseEntity<CoffeeChatErrorResponse> =
        error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "The request is not valid.")

    private fun error(status: HttpStatus, code: String, message: String) =
        ResponseEntity.status(status).body(CoffeeChatErrorResponse(code, message))
}

data class CoffeeChatErrorResponse(
    val code: String,
    val message: String,
    val existingSessionId: UUID? = null,
)
