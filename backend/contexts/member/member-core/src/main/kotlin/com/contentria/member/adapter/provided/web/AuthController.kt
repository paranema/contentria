package com.contentria.member.adapter.provided.web

import com.contentria.member.api.SessionCookieNames
import com.contentria.member.application.provided.CheckHumanUseCase
import com.contentria.member.application.provided.CompleteEmailCodeLoginUseCase
import com.contentria.member.application.provided.CompleteEmailSignUpCommand
import com.contentria.member.application.provided.CompleteEmailSignUpUseCase
import com.contentria.member.application.provided.HumanAction
import com.contentria.member.application.provided.HumanProof
import com.contentria.member.application.provided.LoginWithPasswordUseCase
import com.contentria.member.application.provided.LogoutUseCase
import com.contentria.member.application.provided.MemberUseCaseException
import com.contentria.member.application.provided.RefreshSessionUseCase
import com.contentria.member.application.provided.RequestPasswordResetLinkUseCase
import com.contentria.member.application.provided.ResetPasswordWithLinkUseCase
import com.contentria.member.application.provided.StartEmailCodeLoginUseCase
import com.contentria.member.application.provided.StartEmailSignUpUseCase
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.CookieValue
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/auth")
class AuthController(
    private val startSignUp: StartEmailSignUpUseCase,
    private val completeSignUp: CompleteEmailSignUpUseCase,
    private val loginWithPassword: LoginWithPasswordUseCase,
    private val startCodeLogin: StartEmailCodeLoginUseCase,
    private val completeCodeLogin: CompleteEmailCodeLoginUseCase,
    private val refreshSession: RefreshSessionUseCase,
    private val logout: LogoutUseCase,
    private val requestResetLink: RequestPasswordResetLinkUseCase,
    private val resetPassword: ResetPasswordWithLinkUseCase,
    private val humans: CheckHumanUseCase,
    private val cookies: SessionCookies,
) {

    @PostMapping("/sign-up/start")
    fun startSignUp(
        @Valid @RequestBody request: StartSignUpRequest,
        servletRequest: HttpServletRequest,
    ): ResponseEntity<CodeSentResponse> {
        humans.check(HumanProof(request.recaptchaV3Token, request.recaptchaV2Token), HumanAction.SIGN_UP)
        return ResponseEntity.status(HttpStatus.ACCEPTED)
            .body(CodeSentResponse(startSignUp.start(request.email, servletRequest.remoteAddr)))
    }

    @PostMapping("/sign-up/complete")
    fun completeSignUp(@Valid @RequestBody request: CompleteSignUpRequest): ResponseEntity<SessionResponse> {
        val session = completeSignUp.complete(CompleteEmailSignUpCommand(request.attemptId, request.code, request.password))
        return cookies.respond(ResponseEntity.status(HttpStatus.CREATED), session)
    }

    @PostMapping("/login")
    fun login(@Valid @RequestBody request: LoginRequest): ResponseEntity<SessionResponse> {
        humans.check(HumanProof(request.recaptchaV3Token, request.recaptchaV2Token), HumanAction.LOGIN)
        return cookies.respond(ResponseEntity.ok(), loginWithPassword.login(request.email, request.password))
    }

    /** 계정 존재 여부를 노출하지 않기 위해 가입 여부와 무관하게 202를 반환합니다 (`docs/contexts/member/01-rules.md`, 흐름 6). */
    @PostMapping("/login/code/start")
    fun startCodeLogin(
        @Valid @RequestBody request: StartCodeLoginRequest,
        servletRequest: HttpServletRequest,
    ): ResponseEntity<CodeSentResponse> {
        humans.check(HumanProof(request.recaptchaV3Token, request.recaptchaV2Token), HumanAction.LOGIN_CODE)
        return ResponseEntity.status(HttpStatus.ACCEPTED)
            .body(CodeSentResponse(startCodeLogin.start(request.email, servletRequest.remoteAddr)))
    }

    @PostMapping("/login/code/complete")
    fun completeCodeLogin(@Valid @RequestBody request: CompleteCodeLoginRequest): ResponseEntity<SessionResponse> =
        cookies.respond(ResponseEntity.ok(), completeCodeLogin.complete(request.attemptId, request.code))

    /** 현재 브라우저의 세션만 종료하며, 두 쿠키를 만료시켜 항상 204를 반환합니다. */
    @PostMapping("/logout")
    fun logout(
        @CookieValue(name = SessionCookieNames.REFRESH_TOKEN, required = false) refreshToken: String?,
    ): ResponseEntity<Void> {
        logout.logout(refreshToken)
        return cookies.cleared(ResponseEntity.status(HttpStatus.NO_CONTENT))
    }

    /** 코드 로그인과 마찬가지로 계정 존재 여부와 무관하게 항상 202를 반환합니다. */
    @PostMapping("/password/reset-link")
    fun requestResetLink(
        @Valid @RequestBody request: PasswordResetLinkRequest,
        servletRequest: HttpServletRequest,
    ): ResponseEntity<Void> {
        humans.check(HumanProof(request.recaptchaV3Token, request.recaptchaV2Token), HumanAction.PASSWORD_RESET)
        requestResetLink.requestResetLink(request.email, servletRequest.remoteAddr)
        return ResponseEntity.accepted().build()
    }

    /** 비밀번호 설정·재설정 링크 토큰을 소진하여 기존 세션을 모두 종료하고 새 세션을 시작합니다. */
    @PostMapping("/password/reset")
    fun resetPassword(@Valid @RequestBody request: ResetPasswordRequest): ResponseEntity<SessionResponse> =
        cookies.respond(ResponseEntity.ok(), resetPassword.reset(request.token, request.newPassword))

    @PostMapping("/refresh")
    fun refresh(
        @CookieValue(name = SessionCookieNames.REFRESH_TOKEN, required = false) refreshToken: String?,
    ): ResponseEntity<SessionResponse> {
        val token = refreshToken ?: throw MemberUseCaseException.InvalidSession()
        return cookies.respond(ResponseEntity.ok(), refreshSession.refresh(token))
    }
}
