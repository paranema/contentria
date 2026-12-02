package com.contentria.app.api

import com.contentria.member.api.MemberMailMessage
import com.contentria.member.application.required.AccountNotice
import com.contentria.member.application.required.AccountNoticeSender
import com.contentria.member.application.required.CodePurpose
import com.contentria.member.application.required.HumanVerifier
import com.contentria.member.application.required.InvisibleAssessment
import com.contentria.member.application.required.PasswordLinkPurpose
import com.contentria.member.application.required.PasswordLinkSender
import com.contentria.member.application.required.TransactionalMailSender
import com.contentria.member.application.required.VerificationCodeSender
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/** 실제 메일 발송 대신 인증 코드를 메모리에 기록하는 테스트 대역입니다. */
class RecordingCodeSender : VerificationCodeSender {
    private val codes = ConcurrentHashMap<Pair<String, CodePurpose>, String>()
    override fun send(email: String, code: String, purpose: CodePurpose) { codes[email to purpose] = code }
    fun lastCodeFor(email: String, purpose: CodePurpose = CodePurpose.SIGN_UP): String =
        codes[email to purpose] ?: error("No $purpose code was sent to $email")
    fun sentAnyTo(email: String): Boolean = codes.keys.any { it.first == email }
}

/** 실제 메일 발송 대신 계정 안내 알림을 메모리에 기록하는 테스트 대역입니다. */
class RecordingNoticeSender : AccountNoticeSender {
    private val notices = CopyOnWriteArrayList<Pair<String, AccountNotice>>()
    override fun send(email: String, notice: AccountNotice) { notices += email to notice }
    fun sentTo(email: String): List<AccountNotice> = notices.filter { it.first == email }.map { it.second }
}

/** 실제 메일 발송 대신 비밀번호 링크 토큰을 메모리에 기록하는 테스트 대역입니다. */
class RecordingPasswordLinkSender : PasswordLinkSender {
    private val tokens = ConcurrentHashMap<Pair<String, PasswordLinkPurpose>, String>()
    override fun send(email: String, token: String, purpose: PasswordLinkPurpose) { tokens[email to purpose] = token }
    fun lastTokenFor(email: String, purpose: PasswordLinkPurpose): String =
        tokens[email to purpose] ?: error("No $purpose link was sent to $email")
    fun sentAnyTo(email: String): Boolean = tokens.keys.any { it.first == email }
}

/** 실제 메일 발송 대신 일반 트랜잭션 안내 메일(커피챗 등)을 메모리에 기록하는 테스트 대역입니다. */
class RecordingTransactionalMailSender : TransactionalMailSender {
    private val mails = CopyOnWriteArrayList<Pair<String, MemberMailMessage>>()
    override fun send(email: String, mail: MemberMailMessage) { mails += email to mail }
    fun sentTo(email: String): List<MemberMailMessage> = mails.filter { it.first == email }.map { it.second }
}

/**
 * Google reCAPTCHA를 대신하는 테스트 검증기입니다.
 * [HUMAN] 토큰은 모든 검증을 통과하고 [BOT] 토큰은 v3 점수 미달로 처리하며, 그 외 토큰은 유효하지 않은 토큰으로 거부합니다.
 */
class FakeHumanVerifier : HumanVerifier {
    override fun assessInvisible(token: String): InvisibleAssessment? = when (token) {
        HUMAN -> InvisibleAssessment(0.9, null)
        BOT -> InvisibleAssessment(0.1, null)
        else -> null
    }

    override fun acceptsCheckbox(token: String): Boolean = token == HUMAN

    companion object {
        const val HUMAN = "human"
        const val BOT = "bot"
    }
}

@TestConfiguration
class RecordingSenders {
    @Bean
    @Primary
    fun recordingCodeSender() = RecordingCodeSender()

    @Bean
    @Primary
    fun recordingNoticeSender() = RecordingNoticeSender()

    @Bean
    @Primary
    fun recordingPasswordLinkSender() = RecordingPasswordLinkSender()

    @Bean
    @Primary
    fun recordingTransactionalMailSender() = RecordingTransactionalMailSender()

    @Bean
    @Primary
    fun fakeHumanVerifier() = FakeHumanVerifier()
}
