package com.contentria.member.adapter.required.mail

import com.contentria.member.api.MemberMailMessage
import com.contentria.member.application.required.TransactionalMailSender
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component

/** 로컬 개발 환경 전용(`contentria.member.mail.mode=log`) 구현체로, 이메일 주소는 남기지 않고 발송 분류만 기록합니다. */
@Component
@ConditionalOnProperty(name = ["contentria.member.mail.mode"], havingValue = "log")
class LoggingTransactionalMailSender : TransactionalMailSender {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun send(email: String, mail: MemberMailMessage) {
        log.info("[local mail] transactional mail category={}", mail.category)
    }
}
