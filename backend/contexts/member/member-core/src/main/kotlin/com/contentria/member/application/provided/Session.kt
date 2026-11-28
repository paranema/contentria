package com.contentria.member.application.provided

import java.time.Instant
import java.util.UUID

interface RefreshSessionUseCase {
    /** 리프레시 토큰을 회전하여 기존 토큰을 무효화하고 새 토큰 쌍을 반환합니다. */
    fun refresh(refreshToken: String): IssuedSession
}

interface LogoutUseCase {
    /**
     * [refreshToken]에 해당하는 현재 세션만 종료합니다.
     * 토큰이 없거나 알 수 없거나 이미 회전된 경우에도 오류를 던지지 않고 로그아웃 처리합니다.
     */
    fun logout(refreshToken: String?)
}

data class IssuedSession(
    val accountId: UUID,
    val accessToken: String,
    val accessTokenExpiresAt: Instant,
    val refreshToken: String,
    val refreshTokenExpiresAt: Instant,
)
