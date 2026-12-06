package com.contentria.member.application.service

import com.contentria.member.application.provided.MemberUseCaseException
import com.contentria.member.application.required.AccessTokenCodec
import com.contentria.member.application.required.AccountRepository
import com.contentria.member.application.required.IssuedAccessToken
import com.contentria.member.application.required.RefreshTokenRepository
import com.contentria.member.application.required.VerifiedAccessToken
import com.contentria.member.domain.account.Account
import com.contentria.member.domain.account.AuthProvider
import com.contentria.member.domain.account.FakePasswordHasher
import com.contentria.member.domain.account.Role
import com.contentria.member.domain.session.RefreshToken
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.UUID

class SessionServiceGraceWindowTest {

    private class MutableClock(var current: Instant) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
        override fun instant(): Instant = current
        fun advance(duration: Duration) {
            current = current.plus(duration)
        }
    }

    private fun newFixture(): Triple<SessionService, Account, MutableClock> {
        val clock = MutableClock(Instant.parse("2026-12-06T14:00:00Z"))
        val account = Account.registerWithPassword("grace@contentria.com", FakePasswordHasher().hash("password123!"))
        val accountsById = mutableMapOf(account.id to account)
        val tokensByHash = mutableMapOf<String, RefreshToken>()

        val accountRepo = object : AccountRepository {
            override fun save(account: Account): Account {
                accountsById[account.id] = account
                return account
            }
            override fun findById(id: UUID): Account? = accountsById[id]
            override fun findByIdIn(ids: Collection<UUID>): List<Account> = ids.mapNotNull(accountsById::get)
            override fun findByEmail(email: String): Account? = accountsById.values.firstOrNull { it.email == email }
            override fun findBySocialIdentity(provider: AuthProvider, providerUserId: String): Account? = null
        }

        val tokenRepo = object : RefreshTokenRepository {
            override fun save(token: RefreshToken): RefreshToken {
                tokensByHash[token.tokenHash] = token
                return token
            }
            override fun findByTokenHash(tokenHash: String): RefreshToken? = tokensByHash[tokenHash]
            override fun delete(token: RefreshToken) {
                tokensByHash.remove(token.tokenHash)
            }
            override fun deleteByAccountId(accountId: UUID) {
                tokensByHash.entries.removeIf { it.value.accountId == accountId }
            }
        }

        var seq = 0
        val accessCodec = object : AccessTokenCodec {
            override fun issue(accountId: UUID, roles: Set<Role>, at: Instant): IssuedAccessToken =
                IssuedAccessToken("access-${++seq}", at.plus(Duration.ofMinutes(15)))

            override fun verify(token: String, now: Instant): VerifiedAccessToken? = null
        }

        val service = SessionService(
            accounts = accountRepo,
            refreshTokens = tokenRepo,
            accessTokens = accessCodec,
            policy = SessionPolicy(Duration.ofDays(7), Duration.ofSeconds(10)),
            clock = clock,
        )
        return Triple(service, account, clock)
    }

    @Test
    @DisplayName("유예 구간(10초) 내 이전 리프레시 토큰 재요청에는 새 액세스 토큰과 동일한 회전 리프레시 토큰을 반환하고, 경과 후에는 거부한다")
    fun `grace window serves concurrent refresh and expires after ttl`() {
        val (service, account, clock) = newFixture()
        val initial = service.startFor(account)

        val first = service.refresh(initial.refreshToken)
        assertThat(first.refreshToken).isNotEqualTo(initial.refreshToken)

        // 5초 뒤 동일 이전 토큰으로 도착한 병렬 요청은 유예 구간 내이므로 성공하며 동일한 회전 토큰을 받는다.
        clock.advance(Duration.ofSeconds(5))
        val concurrent = service.refresh(initial.refreshToken)
        assertThat(concurrent.refreshToken).isEqualTo(first.refreshToken)
        assertThat(concurrent.accessToken).isNotEqualTo(first.accessToken)

        // 10초 유예 구간이 지난 뒤 이전 토큰 재사용은 401(InvalidSession)로 거부된다.
        clock.advance(Duration.ofSeconds(6))
        assertThatThrownBy { service.refresh(initial.refreshToken) }
            .isInstanceOf(MemberUseCaseException.InvalidSession::class.java)
    }

    @Test
    @DisplayName("로그아웃하면 유예 구간 내라도 이전 리프레시 토큰으로 재발급할 수 없다")
    fun `logout evicts grace cache immediately`() {
        val (service, account, clock) = newFixture()
        val initial = service.startFor(account)
        val rotated = service.refresh(initial.refreshToken)

        service.logout(rotated.refreshToken)

        clock.advance(Duration.ofSeconds(1))
        assertThatThrownBy { service.refresh(initial.refreshToken) }
            .isInstanceOf(MemberUseCaseException.InvalidSession::class.java)
        assertThatThrownBy { service.refresh(rotated.refreshToken) }
            .isInstanceOf(MemberUseCaseException.InvalidSession::class.java)
    }
}
