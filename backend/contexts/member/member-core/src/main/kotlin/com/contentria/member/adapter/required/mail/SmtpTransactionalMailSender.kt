package com.contentria.member.adapter.required.mail

import com.contentria.member.adapter.required.mail.MemberMailTemplates.sendRenderedMail
import com.contentria.member.api.MemberMailMessage
import com.contentria.member.application.required.TransactionalMailSender
import com.contentria.member.config.MemberProperties
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.stereotype.Component

/** SMTP를 통해 일반 트랜잭션 안내 이메일(플레인 텍스트 및 HTML 멀티파트)을 발송합니다. */
@Component
@ConditionalOnProperty(name = ["contentria.member.mail.mode"], havingValue = "smtp", matchIfMissing = true)
class SmtpTransactionalMailSender(
    private val mailSender: JavaMailSender,
    private val properties: MemberProperties,
) : TransactionalMailSender {

    override fun send(email: String, mail: MemberMailMessage) {
        val rendered = MemberMailTemplates.transactional(mail)
        mailSender.sendRenderedMail(from = properties.mail.from, to = email, mail = rendered)
    }
}
