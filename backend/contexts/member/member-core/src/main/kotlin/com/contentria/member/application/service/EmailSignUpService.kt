package com.contentria.member.application.service

import com.contentria.member.application.provided.CheckMailRateLimitUseCase
import com.contentria.member.application.provided.CompleteEmailSignUpCommand
import com.contentria.member.application.provided.CompleteEmailSignUpUseCase
import com.contentria.member.application.provided.IssuedSession
import com.contentria.member.application.provided.MailSendAction
import com.contentria.member.application.provided.MemberUseCaseException
import com.contentria.member.application.provided.MemberUseCaseException.VerificationFailed.Reason
import com.contentria.member.application.provided.StartEmailSignUpUseCase
import com.contentria.member.application.required.AccountRepository
import com.contentria.member.application.required.CodePurpose
import com.contentria.member.application.required.SignUpAttemptRepository
import com.contentria.member.application.required.VerificationCodeGenerator
import com.contentria.member.application.required.VerificationCodeSender
import com.contentria.member.domain.account.Account
import com.contentria.member.domain.account.EmailAddresses
import com.contentria.member.domain.account.PasswordHasher
import com.contentria.member.domain.signup.SignUpAttempt
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.util.UUID

/** 로컬 이메일 회원가입 유스케이스 구현체입니다 (`docs/contexts/member/01-rules.md`, 흐름 1. 로컬 회원가입). */
@Service
class EmailSignUpService(
    private val accounts: AccountRepository,
    private val attempts: SignUpAttemptRepository,
    private val codes: VerificationCodeGenerator,
    private val codeSender: VerificationCodeSender,
    private val passwordHasher: PasswordHasher,
    private val profiles: ProfileService,
    private val sessions: SessionService,
    private val mailRateLimits: CheckMailRateLimitUseCase,
    private val transactions: TransactionTemplate,
    private val clock: Clock,
) : StartEmailSignUpUseCase, CompleteEmailSignUpUseCase {

    /** 이미 등록된 이메일이면 409 예외를 던지고, 미가입 이메일이면 가입 시도를 생성해 코드를 발송하며 계정은 아직 만들지 않습니다 (흐름 1의 1~2번). */
    @Transactional
    override fun start(email: String, clientIp: String?): UUID {
        val normalized = EmailAddresses.normalize(email)
        rejectIfRegistered(normalized)
        mailRateLimits.checkAndRecord(MailSendAction.SIGN_UP_CODE, normalized, clientIp)

        // 재발송 시 해당 주소로 먼저 발급된 코드를 모두 무효화합니다.
        attempts.deleteByEmail(normalized)

        val code = codes.generate()
        val attempt = attempts.save(SignUpAttempt.start(normalized, code, clock.instant()))
        codeSender.send(normalized, code, CodePurpose.SIGN_UP)
        return attempt.id
    }

    /**
     * 코드가 일치하면 활성 계정(`ACTIVE`), 로컬 자격증명, 프로필을 단일 트랜잭션에서 생성합니다 (흐름 1의 3번).
     *
     * 트랜잭션 안에서 예외를 던지면 실패 횟수 증가까지 롤백되므로, 오입력 횟수를 먼저 커밋한 뒤 실패 예외를 던집니다.
     */
    override fun complete(command: CompleteEmailSignUpCommand): IssuedSession = transactions.runCodeChecked {
        val attempt = attempts.findById(command.attemptId) ?: return@runCodeChecked CodeChecked.Rejected(Reason.EXPIRED)
        attempt.verify(command.code, clock.instant())
            .recordOn(attempt, attempts::save, attempts::delete)
            ?.let { reason ->
                if (reason == Reason.LOCKED) {
                    mailRateLimits.clearCooldown(MailSendAction.SIGN_UP_CODE, attempt.email)
                }
                return@runCodeChecked CodeChecked.Rejected(reason)
            }

        rejectIfRegistered(attempt.email)
        val account = accounts.save(Account.registerWithPassword(attempt.email, passwordHasher.hash(command.rawPassword)))
        profiles.createFor(account.id)
        attempts.delete(attempt)
        mailRateLimits.clearCooldown(MailSendAction.SIGN_UP_CODE, attempt.email)
        CodeChecked.Done(sessions.startFor(account))
    }

    private fun rejectIfRegistered(email: String) {
        val existing = accounts.findByEmail(email) ?: return
        throw MemberUseCaseException.EmailAlreadyRegistered(existing.credentials.map { it.provider.name }.toSet())
    }
}
