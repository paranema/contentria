package com.contentria.member.application.service

import com.contentria.member.application.provided.CheckMailRateLimitUseCase
import com.contentria.member.application.provided.CompleteEmailChangeUseCase
import com.contentria.member.application.provided.IssuedSession
import com.contentria.member.application.provided.MailSendAction
import com.contentria.member.application.provided.MemberUseCaseException
import com.contentria.member.application.provided.MemberUseCaseException.VerificationFailed.Reason
import com.contentria.member.application.provided.StartEmailChangeUseCase
import com.contentria.member.application.required.AccountNotice
import com.contentria.member.application.required.AccountRepository
import com.contentria.member.application.required.CodePurpose
import com.contentria.member.application.required.EmailChangeAttemptRepository
import com.contentria.member.application.required.PasswordTokenRepository
import com.contentria.member.application.required.VerificationCodeGenerator
import com.contentria.member.application.required.VerificationCodeSender
import com.contentria.member.domain.account.EmailAddresses
import com.contentria.member.domain.emailchange.EmailChangeAttempt
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.util.UUID

/**
 * 이메일 변경 유스케이스 구현체입니다 (`docs/contexts/member/01-rules.md`, 흐름 4의 이메일 변경: 새 주소 확인 + 기존 주소 알림, 확인 전까지 미반영).
 *
 * 탈취된 세션만으로 공격자의 이메일로 계정을 옮긴 뒤 비밀번호 재설정 링크로 계정을 완전히 장악하는 공격을 막기 위해,
 * 새 주소뿐 아니라 현재 주소로도 인증 코드를 발송하여 두 코드를 모두 검증합니다.
 */
@Service
class EmailChangeService(
    private val accounts: AccountRepository,
    private val attempts: EmailChangeAttemptRepository,
    private val passwordTokens: PasswordTokenRepository,
    private val codes: VerificationCodeGenerator,
    private val codeSender: VerificationCodeSender,
    private val sessions: SessionService,
    private val mailRateLimits: CheckMailRateLimitUseCase,
    private val events: ApplicationEventPublisher,
    private val transactions: TransactionTemplate,
    private val clock: Clock,
) : StartEmailChangeUseCase, CompleteEmailChangeUseCase {

    @Transactional
    override fun start(accountId: UUID, newEmail: String, clientIp: String?): UUID {
        val account = accounts.loadActive(accountId)
        val normalized = EmailAddresses.normalize(newEmail)
        if (normalized == account.email) throw MemberUseCaseException.EmailUnchanged()
        if (accounts.findByEmail(normalized) != null) throw MemberUseCaseException.EmailInUse()
        mailRateLimits.checkAndRecord(MailSendAction.EMAIL_CHANGE_CODE, account.email, clientIp)

        // 재요청 시 기존에 발급된 코드 쌍을 무효화합니다.
        attempts.deleteByAccountId(account.id)

        val currentAddressCode = codes.generate()
        val newAddressCode = codes.generate()
        val attempt = attempts.save(EmailChangeAttempt.start(account.id, normalized, currentAddressCode, newAddressCode, clock.instant()))
        codeSender.send(account.email, currentAddressCode, CodePurpose.EMAIL_CHANGE_CURRENT)
        codeSender.send(normalized, newAddressCode, CodePurpose.EMAIL_CHANGE_NEW)
        return attempt.id
    }

    override fun complete(accountId: UUID, attemptId: UUID, currentAddressCode: String, newAddressCode: String): IssuedSession =
        transactions.runCodeChecked {
            // 변경을 요청한 본인 계정만 완료할 수 있으며, 타인의 시도 ID는 만료된 것과 동일하게 거부합니다.
            val attempt = attempts.findById(attemptId)?.takeIf { it.accountId == accountId }
                ?: return@runCodeChecked CodeChecked.Rejected(Reason.EXPIRED)
            attempt.verify(currentAddressCode, newAddressCode, clock.instant())
                .recordOn(attempt, attempts::save, attempts::delete)
                ?.let { reason ->
                    if (reason == Reason.LOCKED) {
                        accounts.findById(accountId)?.let {
                            mailRateLimits.clearCooldown(MailSendAction.EMAIL_CHANGE_CODE, it.email)
                        }
                    }
                    return@runCodeChecked CodeChecked.Rejected(reason)
                }
            attempts.delete(attempt)

            val account = accounts.loadActive(accountId)
            // 코드 발송 이후 다른 계정이 먼저 선점했는지 확인하며, 동시 경쟁은 DB 유일성 제약조건이 최종 방어합니다.
            if (accounts.findByEmail(attempt.email) != null) throw MemberUseCaseException.EmailInUse()

            val previous = account.email
            account.changeToVerifiedEmail(attempt.email)
            // 이전 이메일 주소로 이미 발송된 비밀번호 링크가 변경 이후에도 사용되지 않도록 폐기합니다.
            passwordTokens.deleteByAccountId(account.id)
            mailRateLimits.clearCooldown(MailSendAction.EMAIL_CHANGE_CODE, previous)
            events.publishEvent(AccountNoticeRequested(previous, AccountNotice.EmailChanged))
            CodeChecked.Done(sessions.restartFor(account))
        }
}
