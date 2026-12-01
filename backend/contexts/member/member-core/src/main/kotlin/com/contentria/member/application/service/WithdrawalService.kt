package com.contentria.member.application.service

import com.contentria.member.application.provided.CheckMailRateLimitUseCase
import com.contentria.member.application.provided.CompleteWithdrawalUseCase
import com.contentria.member.application.provided.MailSendAction
import com.contentria.member.application.provided.MemberUseCaseException.VerificationFailed.Reason
import com.contentria.member.application.provided.StartWithdrawalUseCase
import com.contentria.member.application.required.AccountRepository
import com.contentria.member.application.required.CodePurpose
import com.contentria.member.application.required.EmailChangeAttemptRepository
import com.contentria.member.application.required.LoginAttemptRepository
import com.contentria.member.application.required.PasswordTokenRepository
import com.contentria.member.application.required.ProfileRepository
import com.contentria.member.application.required.VerificationCodeGenerator
import com.contentria.member.application.required.VerificationCodeSender
import com.contentria.member.application.required.WithdrawalAttemptRepository
import com.contentria.member.domain.withdrawal.WithdrawalAttempt
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.util.UUID

/**
 * 회원 탈퇴 유스케이스 구현체입니다 (`docs/contexts/member/01-rules.md`, 흐름 4의 탈퇴).
 *
 * `ACTIVE` 상태의 계정만 탈퇴할 수 있으며, `SUSPENDED` 계정은 별도 문의를 통해 처리합니다.
 * 종료된 계정의 프로필에 탈퇴 표시가 누락되면 탈퇴 회원이 활동 중인 회원으로 표시되므로,
 * 회원가입에 이어 단일 트랜잭션에서 계정과 프로필 두 애그리거트를 함께 변경합니다.
 */
@Service
class WithdrawalService(
    private val accounts: AccountRepository,
    private val profiles: ProfileRepository,
    private val attempts: WithdrawalAttemptRepository,
    private val emailChanges: EmailChangeAttemptRepository,
    private val loginAttempts: LoginAttemptRepository,
    private val passwordTokens: PasswordTokenRepository,
    private val codes: VerificationCodeGenerator,
    private val codeSender: VerificationCodeSender,
    private val sessions: SessionService,
    private val mailRateLimits: CheckMailRateLimitUseCase,
    private val transactions: TransactionTemplate,
    private val clock: Clock,
) : StartWithdrawalUseCase, CompleteWithdrawalUseCase {

    @Transactional
    override fun start(accountId: UUID, clientIp: String?): UUID {
        val account = accounts.loadActive(accountId)
        mailRateLimits.checkAndRecord(MailSendAction.WITHDRAWAL_CODE, account.email, clientIp)
        attempts.deleteByAccountId(account.id)

        val code = codes.generate()
        val attempt = attempts.save(WithdrawalAttempt.start(account.id, account.email, code, clock.instant()))
        codeSender.send(account.email, code, CodePurpose.WITHDRAWAL)
        return attempt.id
    }

    override fun complete(accountId: UUID, attemptId: UUID, code: String) =
        transactions.runCodeChecked {
            val attempt = attempts.findById(attemptId)?.takeIf { it.accountId == accountId }
                ?: return@runCodeChecked CodeChecked.Rejected(Reason.EXPIRED)
            attempt.verify(code, clock.instant())
                .recordOn(attempt, attempts::save, attempts::delete)
                ?.let { reason ->
                    if (reason == Reason.LOCKED) {
                        mailRateLimits.clearCooldown(MailSendAction.WITHDRAWAL_CODE, attempt.email)
                    }
                    return@runCodeChecked CodeChecked.Rejected(reason)
                }

            val account = accounts.loadActive(accountId)
            val previousEmail = account.email
            account.close()
            profiles.findById(accountId)?.markWithdrawn(clock.instant())

            // 탈퇴 이후 계정에 다시 접근할 수 있는 모든 인증 시도와 토큰·세션을 정리합니다.
            attempts.deleteByAccountId(accountId)
            emailChanges.deleteByAccountId(accountId)
            loginAttempts.deleteByEmail(previousEmail)
            passwordTokens.deleteByAccountId(accountId)
            mailRateLimits.clearCooldown(MailSendAction.WITHDRAWAL_CODE, previousEmail)
            sessions.endAllFor(accountId)
            CodeChecked.Done(Unit)
        }
}
