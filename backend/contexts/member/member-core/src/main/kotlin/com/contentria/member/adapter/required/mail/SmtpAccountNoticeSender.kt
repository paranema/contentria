package com.contentria.member.adapter.required.mail

import com.contentria.member.adapter.required.mail.MemberMailTemplates.sendRenderedMail
import com.contentria.member.application.required.AccountNotice
import com.contentria.member.application.required.AccountNoticeSender
import com.contentria.member.config.MemberProperties
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.stereotype.Component

/** SMTP를 통해 계정 보안 변경 알림 이메일(플레인 텍스트 및 HTML 멀티파트)을 발송합니다. */
@Component
@ConditionalOnProperty(name = ["contentria.member.mail.mode"], havingValue = "smtp", matchIfMissing = true)
class SmtpAccountNoticeSender(
    private val mailSender: JavaMailSender,
    private val properties: MemberProperties,
) : AccountNoticeSender {

    override fun send(email: String, notice: AccountNotice) {
        val mail = MemberMailTemplates.accountNotice(notice)
        mailSender.sendRenderedMail(from = properties.mail.from, to = email, mail = mail)
    }
}
