package com.contentria.member.adapter.required.mail

import com.contentria.member.application.required.AccountNotice
import com.contentria.member.application.required.AccountNoticeSender
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component

/** 로컬 개발 환경 전용(`contentria.member.mail.mode=log`) 구현체로, 이메일 주소는 남기지 않고 알림 종류만 로그에 기록합니다. */
@Component
@ConditionalOnProperty(name = ["contentria.member.mail.mode"], havingValue = "log")
class LoggingAccountNoticeSender : AccountNoticeSender {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun send(email: String, notice: AccountNotice) {
        log.info("[local mail] account notice {}", notice)
    }
}
