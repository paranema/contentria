package com.contentria.member.adapter.required.mail

import com.contentria.member.application.required.AccountNotice
import com.contentria.member.application.required.CodePurpose
import com.contentria.member.application.required.PasswordLinkPurpose
import com.contentria.member.config.MemberProperties
import com.contentria.member.domain.account.AuthProvider
import jakarta.mail.Multipart
import jakarta.mail.Part
import jakarta.mail.Session
import jakarta.mail.internet.MimeMessage
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import java.io.InputStream
import java.util.Properties
import java.util.UUID

/** SMTP 메일 발송기 3종이 한글 플레인 텍스트·HTML 멀티파트 메시지를 올바르게 생성하는지 검증합니다. */
class SmtpMailSendersTest {

    private val properties = MemberProperties(
        accessToken = MemberProperties.AccessToken(UUID.randomUUID().toString()),
    )

    @Test
    fun `인증 코드 메일은 목적별 한글 제목과 이스케이프된 수신 주소 및 코드를 멀티파트로 담는다`() {
        val mailSender = CapturingMailSender()
        val sender = SmtpVerificationCodeSender(mailSender, properties)

        CodePurpose.entries.forEach { purpose ->
            sender.send("reader+<tag>@example.com", "482910", purpose)
        }

        assertThat(mailSender.sent).hasSize(CodePurpose.entries.size)
        val signUpMessage = mailSender.sent.first()
        assertThat(signUpMessage.subject).isEqualTo("[Contentria] 회원가입 인증 코드")
        assertThat(signUpMessage.from.first().toString()).isEqualTo("no-reply@contentria.com")

        val parts = extractTextAndHtml(signUpMessage)
        assertThat(parts.plainText).contains("482910", "reader+<tag>@example.com", "코드는 10분 동안 유효합니다.")
        assertThat(parts.html)
            .contains("Contentria", "482910", "reader+&lt;tag&gt;@example.com", "help@contentria.com")
            .doesNotContain("reader+<tag>@example.com")
    }

    @Test
    fun `비밀번호 링크 메일은 프래그먼트 토큰 주소를 텍스트와 HTML 버튼에 그대로 보존한다`() {
        val mailSender = CapturingMailSender()
        val sender = SmtpPasswordLinkSender(mailSender, properties)

        sender.send("user@example.com", "sample-token-123", PasswordLinkPurpose.RESET)

        val message = mailSender.sent.single()
        assertThat(message.subject).isEqualTo("[Contentria] 비밀번호 재설정 안내")

        val expectedUrl = "http://localhost:3000/password#token=sample-token-123"
        val parts = extractTextAndHtml(message)
        assertThat(parts.plainText).contains(expectedUrl)
        assertThat(parts.html).contains("""href="$expectedUrl"""", "새 비밀번호 설정하기")
    }

    @Test
    fun `계정 보안 알림 메일은 모든 알림 유형을 한글 멀티파트 본문으로 생성한다`() {
        val mailSender = CapturingMailSender()
        val sender = SmtpAccountNoticeSender(mailSender, properties)

        val notices = listOf(
            AccountNotice.SocialProviderLinked(AuthProvider.GOOGLE, automatic = true),
            AccountNotice.SocialProviderLinked(AuthProvider.GOOGLE, automatic = false),
            AccountNotice.SocialProviderUnlinked(AuthProvider.GOOGLE),
            AccountNotice.PasswordChanged,
            AccountNotice.EmailChanged,
        )
        notices.forEach { sender.send("user@example.com", it) }

        assertThat(mailSender.sent).hasSize(notices.size)
        val passwordChanged = extractTextAndHtml(mailSender.sent[3])
        assertThat(passwordChanged.plainText).contains("비밀번호가 변경되었으며")
        assertThat(passwordChanged.html).contains("비밀번호가 변경되었습니다", "help@contentria.com")
    }

    @Test
    fun `신규 소셜 가입 운영자 알림 메일은 공급자 이름과 가입 정보를 이스케이프해 담는다`() {
        val mailSender = CapturingMailSender()
        val sender = SmtpAccountNoticeSender(mailSender, properties)

        sender.send(
            "admin@contentria.com",
            AccountNotice.SocialSignUpOccurred(
                provider = AuthProvider.GOOGLE,
                memberEmail = "friend@gmail.com",
                displayName = "푸른_여우_1234",
                providerFullName = "홍길동 <테스트>",
            ),
        )
        sender.send(
            "admin@contentria.com",
            AccountNotice.SocialSignUpOccurred(
                provider = AuthProvider.GOOGLE,
                memberEmail = "noname@gmail.com",
                displayName = "맑은_바다_5678",
                providerFullName = null,
            ),
        )

        val withName = mailSender.sent[0]
        assertThat(withName.subject).isEqualTo("[Contentria] 새 Google 회원 가입 알림")
        val withNameParts = extractTextAndHtml(withName)
        assertThat(withNameParts.plainText).contains("홍길동 <테스트>", "friend@gmail.com", "푸른_여우_1234")
        assertThat(withNameParts.html)
            .contains("홍길동 &lt;테스트&gt;", "friend@gmail.com", "푸른_여우_1234")
            .doesNotContain("홍길동 <테스트>")

        val withoutNameParts = extractTextAndHtml(mailSender.sent[1])
        assertThat(withoutNameParts.plainText).contains("(미제공)", "noname@gmail.com")
    }

    private data class ExtractedBodies(val plainText: String, val html: String)

    private fun extractTextAndHtml(message: MimeMessage): ExtractedBodies {
        message.saveChanges()
        val texts = mutableListOf<Pair<String, String>>()
        fun collect(part: Part) {
            val content = part.content
            if (content is Multipart) {
                for (i in 0 until content.count) {
                    collect(content.getBodyPart(i))
                }
            } else if (content is String) {
                texts += part.contentType.lowercase() to content
            }
        }
        collect(message)
        return ExtractedBodies(
            plainText = texts.first { it.first.startsWith("text/plain") }.second,
            html = texts.first { it.first.startsWith("text/html") }.second,
        )
    }

    private class CapturingMailSender : JavaMailSender {
        val sent = mutableListOf<MimeMessage>()

        override fun createMimeMessage(): MimeMessage = MimeMessage(Session.getInstance(Properties()))
        override fun createMimeMessage(contentStream: InputStream): MimeMessage =
            MimeMessage(Session.getInstance(Properties()), contentStream)

        override fun send(mimeMessage: MimeMessage) {
            sent += mimeMessage
        }

        override fun send(vararg mimeMessages: MimeMessage) {
            sent += mimeMessages
        }

        override fun send(simpleMessage: SimpleMailMessage) = Unit
        override fun send(vararg simpleMessages: SimpleMailMessage) = Unit
    }
}
