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
import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * 세션 시작과 리프레시 토큰 회전을 담당합니다 (`docs/conventions/security.md`, `docs/design-notes/refresh-token-grace-window.md`).
 *
 * 제출된 리프레시 토큰은 회전 시 즉시 삭제되지만, 동일 토큰으로 거의 동시에 도착한 병렬 갱신 요청(멀티 탭·폴링 등)이
 * 불필요하게 로그아웃되지 않도록 [SessionPolicy.refreshTokenGraceWindow] 동안 직전 회전 결과를 유예 캐시에 보관합니다.
 * 유예 구간 내 재요청에는 새로 서명한 액세스 토큰과 이미 회전된 리프레시 토큰을 반환하며, 로그아웃이나 전체 세션 종료 시 즉시 제거합니다.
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

    private val graceCache = ConcurrentHashMap<String, GraceEntry>()
    private val stripeLocks = Array(LOCK_STRIPES) { ReentrantLock() }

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

    /** 계정의 모든 리프레시 토큰과 유예 캐시를 삭제하여 어떤 기기에서도 세션을 갱신할 수 없게 합니다. */
    fun endAllFor(accountId: UUID) {
        graceCache.entries.removeIf { it.value.accountId == accountId }
        refreshTokens.deleteByAccountId(accountId)
    }

    /** 액세스 토큰 자체는 만료 전까지 유효하며, 브라우저에서는 만료된 쿠키 응답을 통해 제거됩니다. */
    @Transactional
    override fun logout(refreshToken: String?) {
        refreshToken ?: return
        val hash = RefreshToken.hashOf(refreshToken)
        graceCache.entries.removeIf { it.key == hash || it.value.rotatedTokenHash == hash }
        refreshTokens.findByTokenHash(hash)?.let(refreshTokens::delete)
    }

    @Transactional
    override fun refresh(refreshToken: String): IssuedSession {
        val hash = RefreshToken.hashOf(refreshToken)
        return lockFor(hash).withLock {
            val now = clock.instant()
            pruneExpiredGrace(now)

            val grace = graceCache[hash]?.takeIf { !now.isAfter(it.graceUntil) }
            if (grace != null) {
                val account = accounts.findById(grace.accountId)
                    ?.takeIf { it.status.canAuthenticate }
                    ?: throw MemberUseCaseException.InvalidSession()
                val freshAccess = accessTokens.issue(account.id, account.roles, now)
                return@withLock IssuedSession(
                    accountId = account.id,
                    accessToken = freshAccess.value,
                    accessTokenExpiresAt = freshAccess.expiresAt,
                    refreshToken = grace.rotatedRefreshToken,
                    refreshTokenExpiresAt = grace.rotatedRefreshTokenExpiresAt,
                )
            }

            val stored = refreshTokens.findByTokenHash(hash)
                ?: throw MemberUseCaseException.InvalidSession()
            refreshTokens.delete(stored)

            if (!stored.isUsableAt(now)) throw MemberUseCaseException.InvalidSession()

            val account = accounts.findById(stored.accountId)
                ?.takeIf { it.status.canAuthenticate }
                ?: throw MemberUseCaseException.InvalidSession()

            val issued = startFor(account)
            if (!policy.refreshTokenGraceWindow.isZero && !policy.refreshTokenGraceWindow.isNegative) {
                graceCache[hash] = GraceEntry(
                    accountId = account.id,
                    rotatedRefreshToken = issued.refreshToken,
                    rotatedTokenHash = RefreshToken.hashOf(issued.refreshToken),
                    rotatedRefreshTokenExpiresAt = issued.refreshTokenExpiresAt,
                    graceUntil = now.plus(policy.refreshTokenGraceWindow),
                )
            }
            issued
        }
    }

    private fun lockFor(tokenHash: String): ReentrantLock =
        stripeLocks[(tokenHash.hashCode() and Int.MAX_VALUE) % stripeLocks.size]

    private fun pruneExpiredGrace(now: Instant) {
        graceCache.entries.removeIf { now.isAfter(it.value.graceUntil) }
    }

    private data class GraceEntry(
        val accountId: UUID,
        val rotatedRefreshToken: String,
        val rotatedTokenHash: String,
        val rotatedRefreshTokenExpiresAt: Instant,
        val graceUntil: Instant,
    )

    private companion object {
        const val LOCK_STRIPES = 64
    }
}
