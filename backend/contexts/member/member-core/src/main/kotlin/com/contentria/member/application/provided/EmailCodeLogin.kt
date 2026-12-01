package com.contentria.member.application.provided

import java.util.UUID

/** 이메일 코드 로그인을 시작하는 유스케이스입니다 (`docs/contexts/member/01-rules.md`, 흐름 6. 이메일 코드 로그인). */
interface StartEmailCodeLoginUseCase {
    /**
     * [email]을 사용하는 계정이 있으면 로그인 코드를 발송합니다.
     * 가입 여부가 드러나지 않도록 계정 존재 여부와 관계없이 항상 시도 ID를 반환합니다.
     */
    fun start(email: String, clientIp: String? = null): UUID
}

interface CompleteEmailCodeLoginUseCase {
    /** 인증 코드 검증과 계정 로그인 가능 여부 확인을 마치면 새 세션을 시작합니다. */
    fun complete(attemptId: UUID, code: String): IssuedSession
}
