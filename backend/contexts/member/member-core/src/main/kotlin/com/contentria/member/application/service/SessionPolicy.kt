package com.contentria.member.application.service

import java.time.Duration

/** 리프레시 토큰의 유효 기간과 동시 갱신 유예 구간 정책이며, 액세스 토큰의 유효 기간은 코덱이 관리합니다. */
data class SessionPolicy(
    val refreshTokenTtl: Duration,
    val refreshTokenGraceWindow: Duration = Duration.ofSeconds(10),
)
