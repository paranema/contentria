package com.contentria.member.adapter.provided.web

import com.contentria.member.application.provided.ChangePasswordUseCase
import com.contentria.member.application.provided.CompleteEmailChangeUseCase
import com.contentria.member.application.provided.CompleteWithdrawalUseCase
import com.contentria.member.application.provided.RequestPasswordSetupLinkUseCase
import com.contentria.member.application.provided.StartEmailChangeUseCase
import com.contentria.member.application.provided.StartWithdrawalUseCase
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/**
 * 로그인한 사용자의 계정 관리 엔드포인트입니다 (`docs/contexts/member/01-rules.md`, 흐름 4. 계정 관리).
 * 계정의 접근 수단을 변경하는 모든 작업은 다른 세션을 모두 종료하고 새 세션을 발급합니다.
 */
@RestController
@RequestMapping("/me")
class MyAccountController(
    private val changePassword: ChangePasswordUseCase,
    private val requestSetupLink: RequestPasswordSetupLinkUseCase,
    private val startEmailChange: StartEmailChangeUseCase,
    private val completeEmailChange: CompleteEmailChangeUseCase,
    private val startWithdrawal: StartWithdrawalUseCase,
    private val completeWithdrawal: CompleteWithdrawalUseCase,
    private val cookies: SessionCookies,
) {

    @PostMapping("/password")
    fun changePassword(
        @AuthenticationPrincipal accountId: UUID,
        @Valid @RequestBody request: ChangePasswordRequest,
    ): ResponseEntity<SessionResponse> =
        cookies.respond(ResponseEntity.ok(), changePassword.change(accountId, request.currentPassword, request.newPassword))

    /** 소셜 전용 계정을 위한 요청이며, 실제 비밀번호 설정은 발송된 메일 링크를 통해 진행됩니다. */
    @PostMapping("/password/setup-link")
    fun requestSetupLink(
        @AuthenticationPrincipal accountId: UUID,
        servletRequest: HttpServletRequest,
    ): ResponseEntity<Void> {
        requestSetupLink.requestSetupLink(accountId, servletRequest.remoteAddr)
        return ResponseEntity.accepted().build()
    }

    @PostMapping("/email-change/start")
    fun startEmailChange(
        @AuthenticationPrincipal accountId: UUID,
        @Valid @RequestBody request: StartEmailChangeRequest,
        servletRequest: HttpServletRequest,
    ): ResponseEntity<CodeSentResponse> =
        ResponseEntity.status(HttpStatus.ACCEPTED)
            .body(CodeSentResponse(startEmailChange.start(accountId, request.newEmail, servletRequest.remoteAddr)))

    @PostMapping("/email-change/complete")
    fun completeEmailChange(
        @AuthenticationPrincipal accountId: UUID,
        @Valid @RequestBody request: CompleteEmailChangeRequest,
    ): ResponseEntity<SessionResponse> {
        val session = completeEmailChange.complete(accountId, request.attemptId, request.currentAddressCode, request.newAddressCode)
        return cookies.respond(ResponseEntity.ok(), session)
    }

    @PostMapping("/withdrawal/start")
    fun startWithdrawal(
        @AuthenticationPrincipal accountId: UUID,
        servletRequest: HttpServletRequest,
    ): ResponseEntity<CodeSentResponse> =
        ResponseEntity.status(HttpStatus.ACCEPTED)
            .body(CodeSentResponse(startWithdrawal.start(accountId, servletRequest.remoteAddr)))

    /** 현재 세션을 포함한 모든 세션을 종료하고 응답에서 쿠키를 함께 만료시킵니다. */
    @PostMapping("/withdrawal/complete")
    fun completeWithdrawal(
        @AuthenticationPrincipal accountId: UUID,
        @Valid @RequestBody request: CompleteWithdrawalRequest,
    ): ResponseEntity<Void> {
        completeWithdrawal.complete(accountId, request.attemptId, request.code)
        return cookies.cleared(ResponseEntity.status(HttpStatus.NO_CONTENT))
    }
}
