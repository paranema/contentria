package com.contentria.member.application.provided

import java.util.UUID

/** 로컬 이메일 회원가입을 시작하는 유스케이스입니다 (`docs/contexts/member/01-rules.md`, 흐름 1. 로컬 회원가입). */
interface StartEmailSignUpUseCase {
    /** [email]로 인증 코드를 발송하고, 코드 확인 시 함께 제출할 시도 ID를 반환합니다. */
    fun start(email: String, clientIp: String? = null): UUID
}

interface CompleteEmailSignUpUseCase {
    /** 인증 코드가 일치하면 계정과 프로필을 생성하고 새 세션을 시작합니다. */
    fun complete(command: CompleteEmailSignUpCommand): IssuedSession
}

data class CompleteEmailSignUpCommand(
    val attemptId: UUID,
    val code: String,
    val rawPassword: String,
)
