package com.contentria.member.api

/** 세션 토큰을 전달하는 쿠키 이름 상수입니다 (`docs/conventions/security.md`, 토큰). */
object SessionCookieNames {
    const val ACCESS_TOKEN = "accessToken"
    const val REFRESH_TOKEN = "refreshToken"
}
