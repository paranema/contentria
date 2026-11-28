package com.contentria.member.adapter.required.mail

import com.contentria.member.application.required.CodePurpose
import com.contentria.member.application.required.VerificationCodeSender
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component

/**
 * 로컬 개발 환경 전용(`contentria.member.mail.mode=log`) 구현체로, 메일 발송 대신 인증 코드를 로그에 출력합니다.
 * 실제 이메일 주소가 다뤄지는 배포 환경에서는 로깅 규칙(`docs/conventions/logging.md`)에 위배되므로 절대 활성화하지 않습니다.
 */
@Component
@ConditionalOnProperty(name = ["contentria.member.mail.mode"], havingValue = "log")
class LoggingVerificationCodeSender : VerificationCodeSender {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun send(email: String, code: String, purpose: CodePurpose) {
        log.warn("[local mail] {} code {}", purpose, code)
    }
}
