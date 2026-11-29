package com.contentria.member.adapter.required.mail

import com.contentria.member.adapter.required.mail.MemberMailTemplates.sendRenderedMail
import com.contentria.member.application.required.CodePurpose
import com.contentria.member.application.required.VerificationCodeSender
import com.contentria.member.config.MemberProperties
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.stereotype.Component

/** SMTP를 통해 인증 코드 이메일(플레인 텍스트 및 HTML 멀티파트)을 발송합니다. */
@Component
@ConditionalOnProperty(name = ["contentria.member.mail.mode"], havingValue = "smtp", matchIfMissing = true)
class SmtpVerificationCodeSender(
    private val mailSender: JavaMailSender,
    private val properties: MemberProperties,
) : VerificationCodeSender {

    override fun send(email: String, code: String, purpose: CodePurpose) {
        val mail = MemberMailTemplates.verificationCode(
            email = email,
            code = code,
            purpose = purpose,
            validityNotice = properties.mail.codeValidityNotice,
        )
        mailSender.sendRenderedMail(from = properties.mail.from, to = email, mail = mail)
    }
}
