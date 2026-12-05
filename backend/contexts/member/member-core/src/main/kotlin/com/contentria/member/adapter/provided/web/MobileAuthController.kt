package com.contentria.member.adapter.provided.web

import com.contentria.member.adapter.provided.web.social.MobileSocialCodeCodec
import com.contentria.member.application.provided.CompleteEmailSignUpCommand
import com.contentria.member.application.provided.CompleteEmailSignUpUseCase
import com.contentria.member.application.provided.LoginWithPasswordUseCase
import com.contentria.member.application.provided.LogoutUseCase
import com.contentria.member.application.provided.RefreshSessionUseCase
import com.contentria.member.application.provided.StartEmailSignUpUseCase
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * 네이티브 모바일 앱(Bearer 토큰 + SecureStore)을 위한 인증 엔드포인트입니다.
 *
 * 웹 브라우저용 `/auth` 경로는 `HttpOnly` 쿠키만 사용하고 응답 본문에 토큰 원문을 노출하지 않는 반면,
 * 모바일 앱은 쿠키 저장소를 쓰지 않으므로 전용 경로에서 액세스·리프레시 토큰 쌍을 JSON 본문으로 반환합니다.
 * 발급된 액세스 토큰은 호스트 애플리케이션의 `AccessTokenAuthenticationFilter`에서 `Authorization: Bearer` 헤더로 검증됩니다.
 */
@RestController
@RequestMapping("/auth/mobile")
class MobileAuthController(
    private val startSignUp: StartEmailSignUpUseCase,
    private val completeSignUp: CompleteEmailSignUpUseCase,
    private val loginWithPassword: LoginWithPasswordUseCase,
    private val refreshSession: RefreshSessionUseCase,
    private val logout: LogoutUseCase,
    private val mobileSocialCodes: MobileSocialCodeCodec,
) {

    @PostMapping("/sign-up/start")
    fun startSignUp(
        @Valid @RequestBody request: StartSignUpRequest,
        servletRequest: HttpServletRequest,
    ): ResponseEntity<CodeSentResponse> =
        ResponseEntity.status(HttpStatus.ACCEPTED)
            .body(CodeSentResponse(startSignUp.start(request.email, servletRequest.remoteAddr)))

    @PostMapping("/sign-up/complete")
    fun completeSignUp(@Valid @RequestBody request: CompleteSignUpRequest): ResponseEntity<MobileSessionResponse> {
        val session = completeSignUp.complete(CompleteEmailSignUpCommand(request.attemptId, request.code, request.password))
        return ResponseEntity.status(HttpStatus.CREATED).body(MobileSessionResponse.from(session))
    }

    @PostMapping("/login")
    fun login(@Valid @RequestBody request: LoginRequest): ResponseEntity<MobileSessionResponse> =
        ResponseEntity.ok(MobileSessionResponse.from(loginWithPassword.login(request.email, request.password)))

    @PostMapping("/refresh")
    fun refresh(@Valid @RequestBody request: MobileRefreshRequest): ResponseEntity<MobileSessionResponse> =
        ResponseEntity.ok(MobileSessionResponse.from(refreshSession.refresh(request.refreshToken)))

    @PostMapping("/logout")
    fun logout(@RequestBody(required = false) request: MobileLogoutRequest?): ResponseEntity<Void> {
        logout.logout(request?.refreshToken)
        return ResponseEntity.noContent().build()
    }

    @PostMapping("/social/exchange")
    fun exchangeSocialCode(@Valid @RequestBody request: MobileSocialExchangeRequest): ResponseEntity<MobileSessionResponse> =
        ResponseEntity.ok(MobileSessionResponse.from(mobileSocialCodes.consume(request.code)))
}
