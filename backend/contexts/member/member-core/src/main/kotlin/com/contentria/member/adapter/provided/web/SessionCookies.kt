package com.contentria.member.adapter.provided.web

import com.contentria.member.api.SessionCookieNames
import com.contentria.member.application.provided.IssuedSession
import com.contentria.member.config.MemberProperties
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders
import org.springframework.http.ResponseCookie
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.Duration
import java.time.Instant

/** 세션 쿠키를 생성하고 만료 처리합니다 (`docs/conventions/security.md`, 쿠키: `HttpOnly`, 설정 기반 `Secure`, `SameSite=Lax`). */
@Component
class SessionCookies(
    private val properties: MemberProperties,
    private val clock: Clock,
) {

    fun respond(status: ResponseEntity.BodyBuilder, session: IssuedSession): ResponseEntity<SessionResponse> =
        status
            .header(HttpHeaders.SET_COOKIE, *cookiesFor(session))
            .body(SessionResponse(session.accountId, session.accessTokenExpiresAt))

    /** 서버에서 종료된 세션을 브라우저에서도 제거하도록 두 쿠키를 즉시 만료시킵니다. */
    fun cleared(status: ResponseEntity.BodyBuilder): ResponseEntity<Void> =
        status
            .header(HttpHeaders.SET_COOKIE, expired(SessionCookieNames.ACCESS_TOKEN), expired(SessionCookieNames.REFRESH_TOKEN))
            .build()

    /** 소셜 로그인 콜백처럼 응답 본문 없이 리다이렉트하는 응답에 세션 쿠키를 기록합니다. */
    fun write(response: HttpServletResponse, session: IssuedSession) {
        cookiesFor(session).forEach { response.addHeader(HttpHeaders.SET_COOKIE, it) }
    }

    private fun cookiesFor(session: IssuedSession): Array<String> = arrayOf(
        cookie(SessionCookieNames.ACCESS_TOKEN, session.accessToken, session.accessTokenExpiresAt),
        cookie(SessionCookieNames.REFRESH_TOKEN, session.refreshToken, session.refreshTokenExpiresAt),
    )

    private fun expired(name: String): String =
        ResponseCookie.from(name, "")
            .httpOnly(true)
            .secure(properties.cookie.secure)
            .sameSite("Lax")
            .path("/")
            .maxAge(Duration.ZERO)
            .build()
            .toString()

    private fun cookie(name: String, value: String, expiresAt: Instant): String =
        ResponseCookie.from(name, value)
            .httpOnly(true)
            .secure(properties.cookie.secure)
            .sameSite("Lax")
            .path("/")
            .maxAge(Duration.between(clock.instant(), expiresAt))
            .build()
            .toString()
}
