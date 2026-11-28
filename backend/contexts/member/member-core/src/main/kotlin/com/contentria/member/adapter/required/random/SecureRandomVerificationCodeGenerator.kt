package com.contentria.member.adapter.required.random

import com.contentria.member.application.required.VerificationCodeGenerator
import org.springframework.stereotype.Component
import java.security.SecureRandom

/** 암호학적으로 안전한 난수 생성기로 6자리 숫자 인증 코드를 생성합니다 (`docs/contexts/member/01-rules.md`, 흐름 1: 코드 생성). */
@Component
class SecureRandomVerificationCodeGenerator : VerificationCodeGenerator {

    private val random = SecureRandom()

    override fun generate(): String = "%06d".format(random.nextInt(1_000_000))
}
