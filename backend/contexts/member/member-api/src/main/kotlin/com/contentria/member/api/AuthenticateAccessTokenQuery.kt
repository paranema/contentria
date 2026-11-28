package com.contentria.member.api

import java.util.UUID

/**
 * 액세스 토큰으로 발급 대상 계정을 조회합니다.
 * 회원 엔드포인트를 제공하는 모든 애플리케이션의 요청 인증 필터에서 사용하며,
 * 이 컨텍스트가 발급한 유효하고 만료되지 않은 토큰이 아니면 `null`을 반환합니다.
 */
interface AuthenticateAccessTokenQuery {
    fun authenticate(accessToken: String): AuthenticatedAccount?
}

data class AuthenticatedAccount(val accountId: UUID, val roles: Set<String>)
