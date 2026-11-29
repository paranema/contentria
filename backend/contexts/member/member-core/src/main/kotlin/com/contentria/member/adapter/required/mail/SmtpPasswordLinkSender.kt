package com.contentria.member.adapter.required.mail

import com.contentria.member.adapter.required.mail.MemberMailTemplates.sendRenderedMail
import com.contentria.member.application.required.PasswordLinkPurpose
import com.contentria.member.application.required.PasswordLinkSender
import com.contentria.member.config.MemberProperties
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.stereotype.Component

/**
 * 토큰을 URL 프래그먼트(`#token=`)에 담아 비밀번호 설정·재설정 이메일을 발송합니다.
 * 브라우저는 프래그먼트를 서버로 전송하지 않으므로 토큰이 액세스 로그나 `Referer` 헤더에 남지 않으며,
 * 프론트엔드가 프래그먼트에서 토큰을 읽어 API로 전달합니다.
 */
@Component
@ConditionalOnProperty(name = ["contentria.member.mail.mode"], havingValue = "smtp", matchIfMissing = true)
class SmtpPasswordLinkSender(
    private val mailSender: JavaMailSender,
    private val properties: MemberProperties,
) : PasswordLinkSender {

    override fun send(email: String, token: String, purpose: PasswordLinkPurpose) {
        val mail = MemberMailTemplates.passwordLink(
            linkUrl = properties.password.linkUrl,
            token = token,
            purpose = purpose,
        )
        mailSender.sendRenderedMail(from = properties.mail.from, to = email, mail = mail)
    }
}
