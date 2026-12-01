package com.contentria.member.application.service

import com.contentria.member.application.provided.CheckMailRateLimitUseCase
import com.contentria.member.application.provided.CompleteEmailCodeLoginUseCase
import com.contentria.member.application.provided.IssuedSession
import com.contentria.member.application.provided.MailSendAction
import com.contentria.member.application.provided.MemberUseCaseException.VerificationFailed.Reason
import com.contentria.member.application.provided.StartEmailCodeLoginUseCase
import com.contentria.member.application.required.AccountRepository
import com.contentria.member.application.required.CodePurpose
import com.contentria.member.application.required.LoginAttemptRepository
import com.contentria.member.application.required.VerificationCodeGenerator
import com.contentria.member.application.required.VerificationCodeSender
import com.contentria.member.domain.account.EmailAddresses
import com.contentria.member.domain.login.LoginAttempt
import com.contentria.shared.id.Ids
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.util.UUID

/** 이메일 코드 로그인 유스케이스 구현체입니다 (`docs/contexts/member/01-rules.md`, 흐름 6. 이메일 코드 로그인). */
@Service
class EmailCodeLoginService(
    private val accounts: AccountRepository,
    private val attempts: LoginAttemptRepository,
    private val codes: VerificationCodeGenerator,
    private val codeSender: VerificationCodeSender,
    private val sessions: SessionService,
    private val mailRateLimits: CheckMailRateLimitUseCase,
    private val transactions: TransactionTemplate,
    private val clock: Clock,
) : StartEmailCodeLoginUseCase, CompleteEmailCodeLoginUseCase {

    /**
     * 계정이 없으면 코드를 발송하지 않고, 계정이 있으면 로그인 시도를 저장하고 코드를 발송합니다 (흐름 6의 1~2번).
     *
     * 가입 여부가 응답 차이로 드러나지 않도록 미가입 이메일에도 동일한 속도 제한을 먼저 적용합니다.
     */
    @Transactional
    override fun start(email: String, clientIp: String?): UUID {
        val normalized = EmailAddresses.normalize(email)
        mailRateLimits.checkAndRecord(MailSendAction.LOGIN_CODE, normalized, clientIp)
        if (accounts.findByEmail(normalized) == null) return Ids.newId()

        // 재발송 시 해당 주소로 먼저 발급된 코드를 모두 무효화합니다.
        attempts.deleteByEmail(normalized)

        val code = codes.generate()
        val attempt = attempts.save(LoginAttempt.start(normalized, code, clock.instant()))
        codeSender.send(normalized, code, CodePurpose.LOGIN)
        return attempt.id
    }

    /**
     * 코드가 일치하고 계정이 `ACTIVE` 상태이면 세션을 시작합니다 (흐름 6의 3번).
     *
     * 회원가입과 마찬가지로 코드 오입력 횟수를 먼저 커밋한 뒤 실패 예외를 던집니다.
     */
    override fun complete(attemptId: UUID, code: String): IssuedSession = transactions.runCodeChecked {
        val attempt = attempts.findById(attemptId) ?: return@runCodeChecked CodeChecked.Rejected(Reason.EXPIRED)
        attempt.verify(code, clock.instant())
            .recordOn(attempt, attempts::save, attempts::delete)
            ?.let { reason ->
                if (reason == Reason.LOCKED) {
                    mailRateLimits.clearCooldown(MailSendAction.LOGIN_CODE, attempt.email)
                }
                return@runCodeChecked CodeChecked.Rejected(reason)
            }
        attempts.delete(attempt)
        mailRateLimits.clearCooldown(MailSendAction.LOGIN_CODE, attempt.email)

        // 코드 발송 이후 이메일이 변경되었거나 탈퇴로 익명화되었을 수 있으므로 다시 조회합니다.
        val account = accounts.findByEmail(attempt.email) ?: return@runCodeChecked CodeChecked.Rejected(Reason.EXPIRED)

        // ACTIVE가 아닌 계정은 예외로 거부되어 시도 삭제도 함께 롤백되며, 만료 전 재시도 시에도 동일하게 거부됩니다.
        account.authenticateWithEmailCode(attempt.email)
        CodeChecked.Done(sessions.startFor(account))
    }
}
