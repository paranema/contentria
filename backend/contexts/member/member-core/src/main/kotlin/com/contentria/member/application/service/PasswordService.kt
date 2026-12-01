package com.contentria.member.application.service

import com.contentria.member.application.provided.ChangePasswordUseCase
import com.contentria.member.application.provided.CheckMailRateLimitUseCase
import com.contentria.member.application.provided.IssuedSession
import com.contentria.member.application.provided.MailSendAction
import com.contentria.member.application.provided.MemberUseCaseException
import com.contentria.member.application.provided.RequestPasswordResetLinkUseCase
import com.contentria.member.application.provided.RequestPasswordSetupLinkUseCase
import com.contentria.member.application.provided.ResetPasswordWithLinkUseCase
import com.contentria.member.application.required.AccountNotice
import com.contentria.member.application.required.AccountRepository
import com.contentria.member.application.required.PasswordLinkPurpose
import com.contentria.member.application.required.PasswordLinkSender
import com.contentria.member.application.required.PasswordTokenRepository
import com.contentria.member.domain.account.Account
import com.contentria.member.domain.account.AccountException
import com.contentria.member.domain.account.AuthProvider
import com.contentria.member.domain.account.EmailAddresses
import com.contentria.member.domain.account.PasswordHasher
import com.contentria.member.domain.password.PasswordToken
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

/** 비밀번호 최초 설정, 변경, 재설정을 처리하는 유스케이스 구현체입니다 (`docs/contexts/member/01-rules.md`, 흐름 4). */
@Service
class PasswordService(
    private val accounts: AccountRepository,
    private val tokens: PasswordTokenRepository,
    private val hasher: PasswordHasher,
    private val linkSender: PasswordLinkSender,
    private val sessions: SessionService,
    private val mailRateLimits: CheckMailRateLimitUseCase,
    private val events: ApplicationEventPublisher,
    private val clock: Clock,
) : ChangePasswordUseCase, RequestPasswordSetupLinkUseCase, RequestPasswordResetLinkUseCase, ResetPasswordWithLinkUseCase {

    @Transactional
    override fun change(accountId: UUID, currentPassword: String, newPassword: String): IssuedSession {
        val account = accounts.loadActive(accountId)
        if (!account.hasCredentialFor(AuthProvider.EMAIL)) throw MemberUseCaseException.PasswordNotSet()

        try {
            account.authenticateWithPassword(currentPassword, hasher)
        } catch (e: AccountException.InvalidCredentials) {
            throw MemberUseCaseException.CurrentPasswordMismatch()
        }
        return setPassword(account, newPassword)
    }

    /** 로그인 세션만으로는 최초 비밀번호를 바로 등록할 수 없으며, 발송된 링크를 통해서만 설정합니다. */
    @Transactional
    override fun requestSetupLink(accountId: UUID, clientIp: String?) {
        val account = accounts.loadActive(accountId)
        if (account.hasCredentialFor(AuthProvider.EMAIL)) throw MemberUseCaseException.PasswordAlreadySet()
        mailRateLimits.checkAndRecord(MailSendAction.PASSWORD_SETUP_LINK, account.email, clientIp)
        sendLink(account, PasswordLinkPurpose.SETUP)
    }

    /** 미가입 이메일이거나 로그인할 수 없는 계정에는 링크를 발송하지 않으며, 외부 응답으로는 구분할 수 없도록 동일한 속도 제한을 적용합니다. */
    @Transactional
    override fun requestResetLink(email: String, clientIp: String?) {
        val normalized = EmailAddresses.normalize(email)
        mailRateLimits.checkAndRecord(MailSendAction.PASSWORD_RESET_LINK, normalized, clientIp)
        val account = accounts.findByEmail(normalized)
            ?.takeIf { it.status.canAuthenticate }
            ?: return
        sendLink(account, PasswordLinkPurpose.RESET)
    }

    @Transactional
    override fun reset(token: String, newPassword: String): IssuedSession {
        val stored = tokens.findByTokenHash(PasswordToken.hashOf(token))
            ?.takeIf { it.isUsableAt(clock.instant()) }
            ?: throw MemberUseCaseException.InvalidPasswordToken()
        val account = accounts.findById(stored.accountId)
            ?.takeIf { it.status.canAuthenticate }
            ?: throw MemberUseCaseException.InvalidPasswordToken()
        return setPassword(account, newPassword)
    }

    /** 방금 사용한 토큰을 포함한 모든 미사용 비밀번호 링크 토큰을 삭제하고 다른 세션을 모두 종료합니다. */
    private fun setPassword(account: Account, newPassword: String): IssuedSession {
        account.setPassword(hasher.hash(newPassword))
        tokens.deleteByAccountId(account.id)
        mailRateLimits.clearCooldown(MailSendAction.PASSWORD_RESET_LINK, account.email)
        mailRateLimits.clearCooldown(MailSendAction.PASSWORD_SETUP_LINK, account.email)
        events.publishEvent(AccountNoticeRequested(account.email, AccountNotice.PasswordChanged))
        return sessions.restartFor(account)
    }

    /** 새 링크를 발급하면 이전에 발급된 모든 비밀번호 링크 토큰을 무효화합니다. */
    private fun sendLink(account: Account, purpose: PasswordLinkPurpose) {
        tokens.deleteByAccountId(account.id)
        val issued = PasswordToken.issue(account.id, clock.instant())
        tokens.save(issued.token)
        linkSender.send(account.email, issued.rawValue, purpose)
    }
}
