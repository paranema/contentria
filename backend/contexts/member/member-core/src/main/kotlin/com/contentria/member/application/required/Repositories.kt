package com.contentria.member.application.required

import com.contentria.member.domain.account.Account
import com.contentria.member.domain.account.AccountStatus
import com.contentria.member.domain.account.AuthProvider
import com.contentria.member.domain.account.Role
import com.contentria.member.domain.emailchange.EmailChangeAttempt
import com.contentria.member.domain.login.LoginAttempt
import com.contentria.member.domain.password.PasswordToken
import com.contentria.member.domain.profile.Profile
import com.contentria.member.domain.session.RefreshToken
import com.contentria.member.domain.signup.SignUpAttempt
import com.contentria.member.domain.withdrawal.WithdrawalAttempt
import org.springframework.data.repository.Repository
import java.time.Instant
import java.util.UUID

// 필요한 메서드만 명시적으로 노출하는 Spring Data 마커 리포지토리입니다 (docs/architecture/02-context-architecture.md, 리포지토리).

interface AccountRepository : Repository<Account, UUID> {
    fun save(account: Account): Account
    fun findById(id: UUID): Account?
    fun findByIdIn(ids: Collection<UUID>): List<Account>
    fun findByEmail(email: String): Account?

    /** 소셜 신원을 소유한 계정을 조회하며, [Account]에 정의된 동명의 `@NamedQuery`를 실행합니다. */
    fun findBySocialIdentity(provider: AuthProvider, providerUserId: String): Account?
}

/** 관리자 콘솔의 회원 집계·검색·페이지 조회를 담당하는 전용 마커 리포지토리입니다. */
interface AdminAccountQueryRepository : Repository<Account, UUID> {
    fun count(): Long
    fun countByStatus(status: AccountStatus): Long
    fun countByCreatedAtGreaterThanEqualAndStatusNot(since: Instant, excluded: AccountStatus): Long
    fun countActiveByRole(role: Role): Long

    fun findForAdmin(pattern: String, statuses: Collection<AccountStatus>, limit: Int, offset: Int): List<Account>
    fun countForAdmin(pattern: String, statuses: Collection<AccountStatus>): Long

    fun findAdminsForAdmin(
        pattern: String,
        statuses: Collection<AccountStatus>,
        role: Role,
        limit: Int,
        offset: Int,
    ): List<Account>

    fun countAdminsForAdmin(pattern: String, statuses: Collection<AccountStatus>, role: Role): Long
}

interface ProfileRepository : Repository<Profile, UUID> {
    fun save(profile: Profile): Profile
    fun findById(id: UUID): Profile?
    fun findByIdIn(ids: Collection<UUID>): List<Profile>
    fun existsByDisplayName(displayName: String): Boolean
}

interface SignUpAttemptRepository : Repository<SignUpAttempt, UUID> {
    fun save(attempt: SignUpAttempt): SignUpAttempt
    fun findById(id: UUID): SignUpAttempt?
    fun deleteByEmail(email: String)
    fun delete(attempt: SignUpAttempt)
}

interface LoginAttemptRepository : Repository<LoginAttempt, UUID> {
    fun save(attempt: LoginAttempt): LoginAttempt
    fun findById(id: UUID): LoginAttempt?
    fun deleteByEmail(email: String)
    fun delete(attempt: LoginAttempt)
}

interface RefreshTokenRepository : Repository<RefreshToken, UUID> {
    fun save(token: RefreshToken): RefreshToken
    fun findByTokenHash(tokenHash: String): RefreshToken?
    fun delete(token: RefreshToken)
    fun deleteByAccountId(accountId: UUID)
}

interface PasswordTokenRepository : Repository<PasswordToken, UUID> {
    fun save(token: PasswordToken): PasswordToken
    fun findByTokenHash(tokenHash: String): PasswordToken?
    fun deleteByAccountId(accountId: UUID)
}

interface EmailChangeAttemptRepository : Repository<EmailChangeAttempt, UUID> {
    fun save(attempt: EmailChangeAttempt): EmailChangeAttempt
    fun findById(id: UUID): EmailChangeAttempt?
    fun deleteByAccountId(accountId: UUID)
    fun delete(attempt: EmailChangeAttempt)
}

interface WithdrawalAttemptRepository : Repository<WithdrawalAttempt, UUID> {
    fun save(attempt: WithdrawalAttempt): WithdrawalAttempt
    fun findById(id: UUID): WithdrawalAttempt?
    fun deleteByAccountId(accountId: UUID)
    fun delete(attempt: WithdrawalAttempt)
}
