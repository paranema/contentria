package com.contentria.member.application.service

import com.contentria.member.application.provided.IssuedSession
import com.contentria.member.application.provided.LogoutUseCase
import com.contentria.member.application.provided.MemberUseCaseException
import com.contentria.member.application.provided.RefreshSessionUseCase
import com.contentria.member.application.required.AccessTokenCodec
import com.contentria.member.application.required.AccountRepository
import com.contentria.member.application.required.RefreshTokenRepository
import com.contentria.member.domain.account.Account
import com.contentria.member.domain.account.Role
import com.contentria.member.domain.session.RefreshToken
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

/**
 * 세션 시작과 리프레시 토큰 회전을 담당합니다 (`docs/conventions/security.md`, 리프레시 토큰 회전).
 *
 * 제출된 리프레시 토큰은 새 토큰을 발급하기 전에 즉시 삭제되므로 이미 회전된 토큰은 조회되지 않습니다.
 * 동일 토큰으로 들어온 동시 갱신 요청에 대한 유예 구간은 아직 두지 않아 두 번째 요청은 실패합니다
 * (기존 방식은 `docs/design-notes/refresh-token-grace-window.md`를 참고합니다).
 */
@Service
class SessionService(
    private val accounts: AccountRepository,
    private val refreshTokens: RefreshTokenRepository,
    private val accessTokens: AccessTokenCodec,
    private val policy: SessionPolicy,
    private val clock: Clock,
    private val seedPolicy: AdminSeedPolicy = AdminSeedPolicy(),
) : RefreshSessionUseCase, LogoutUseCase {

    /** 계정 인증을 마친 뒤 호출자의 트랜잭션 안에서 새 세션을 발급합니다. 시드 관리자 이메일이면 ADMIN 역할을 함께 보장합니다. */
    fun startFor(account: Account): IssuedSession {
        if (account.status.canAuthenticate && seedPolicy.isSeedAdmin(account.email) && !account.hasRole(Role.ADMIN)) {
            account.grant(Role.ADMIN)
        }
        val now = clock.instant()
        val access = accessTokens.issue(account.id, account.roles, now)
        val refresh = RefreshToken.issue(account.id, now, policy.refreshTokenTtl)
        refreshTokens.save(refresh.token)
        return IssuedSession(
            accountId = account.id,
            accessToken = access.value,
            accessTokenExpiresAt = access.expiresAt,
            refreshToken = refresh.rawValue,
            refreshTokenExpiresAt = refresh.token.expiresAt,
        )
    }

    /**
     * 계정의 모든 기존 세션을 종료하고 호출자를 위한 새 세션을 시작합니다 (`docs/contexts/member/01-rules.md`, 공통, 세션 무효화).
     * 다른 기기에 이미 발급된 액세스 토큰은 만료 시각까지 유효합니다.
     */
    fun restartFor(account: Account): IssuedSession {
        endAllFor(account.id)
        return startFor(account)
    }

    /** 계정의 모든 리프레시 토큰을 삭제하여 어떤 기기에서도 세션을 갱신할 수 없게 합니다. */
    fun endAllFor(accountId: UUID) {
        refreshTokens.deleteByAccountId(accountId)
    }

    /** 액세스 토큰 자체는 만료 전까지 유효하며, 브라우저에서는 만료된 쿠키 응답을 통해 제거됩니다. */
    @Transactional
    override fun logout(refreshToken: String?) {
        refreshToken ?: return
        refreshTokens.findByTokenHash(RefreshToken.hashOf(refreshToken))?.let(refreshTokens::delete)
    }

    @Transactional
    override fun refresh(refreshToken: String): IssuedSession {
        val stored = refreshTokens.findByTokenHash(RefreshToken.hashOf(refreshToken))
            ?: throw MemberUseCaseException.InvalidSession()
        refreshTokens.delete(stored)

        if (!stored.isUsableAt(clock.instant())) throw MemberUseCaseException.InvalidSession()

        val account = accounts.findById(stored.accountId)
            ?.takeIf { it.status.canAuthenticate }
            ?: throw MemberUseCaseException.InvalidSession()

        return startFor(account)
    }
}
