package com.contentria.member.adapter.required.mail

import com.contentria.member.application.required.PasswordLinkPurpose
import com.contentria.member.application.required.PasswordLinkSender
import com.contentria.member.config.MemberProperties
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component

/** 로컬 개발 환경 전용(`contentria.member.mail.mode=log`) 구현체로, 메일 발송 대신 비밀번호 링크를 로그에 출력합니다. */
@Component
@ConditionalOnProperty(name = ["contentria.member.mail.mode"], havingValue = "log")
class LoggingPasswordLinkSender(private val properties: MemberProperties) : PasswordLinkSender {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun send(email: String, token: String, purpose: PasswordLinkPurpose) {
        log.warn("[local mail] {} link {}#token={}", purpose, properties.password.linkUrl, token)
    }
}
