package com.contentria.app.api.security

import com.contentria.member.api.AuthenticateAccessTokenQuery
import com.contentria.member.api.SessionCookieNames
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.filter.OncePerRequestFilter

/**
 * Authorization 헤더 또는 액세스 토큰 쿠키에서 토큰을 읽어 회원 컨텍스트 검증을 통과하면 계정 ID를 인증 주체로 설정합니다.
 * 유효하지 않은 토큰은 오류를 발생시키지 않고 익명 요청으로 유지하며, 이후 인가 규칙에서 허용 여부를 판단합니다.
 */
class AccessTokenAuthenticationFilter(
    private val accessTokens: AuthenticateAccessTokenQuery,
) : OncePerRequestFilter() {

    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        val token = bearerToken(request) ?: cookieToken(request)
        val account = token?.let(accessTokens::authenticate)
        if (account != null) {
            val authorities = account.roles.map { SimpleGrantedAuthority("ROLE_$it") }
            SecurityContextHolder.getContext().authentication =
                UsernamePasswordAuthenticationToken(account.accountId, null, authorities)
        }
        chain.doFilter(request, response)
    }

    private fun bearerToken(request: HttpServletRequest): String? =
        request.getHeader(HttpHeaders.AUTHORIZATION)
            ?.takeIf { it.startsWith(BEARER) }
            ?.removePrefix(BEARER)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

    private fun cookieToken(request: HttpServletRequest): String? =
        request.cookies?.firstOrNull { it.name == SessionCookieNames.ACCESS_TOKEN }?.value

    private companion object {
        const val BEARER = "Bearer "
    }
}
