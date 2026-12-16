package com.contentria.member.application.service

import com.contentria.member.application.provided.VerifiedSocialIdentity
import com.contentria.member.application.required.AccessTokenCodec
import com.contentria.member.application.required.AccountNotice
import com.contentria.member.application.required.AccountRepository
import com.contentria.member.application.required.IssuedAccessToken
import com.contentria.member.application.required.ProfileRepository
import com.contentria.member.application.required.RefreshTokenRepository
import com.contentria.member.application.required.VerifiedAccessToken
import com.contentria.member.domain.account.Account
import com.contentria.member.domain.account.AuthProvider
import com.contentria.member.domain.account.FakePasswordHasher
import com.contentria.member.domain.account.Role
import com.contentria.member.domain.profile.DisplayNameGenerator
import com.contentria.member.domain.profile.Profile
import com.contentria.member.domain.session.RefreshToken
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.context.ApplicationEventPublisher
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.util.Random
import java.util.UUID

class SocialLoginAdminNotifyTest {

    private class Fixture(recipientEmail: String?) {
        val accountsById = linkedMapOf<UUID, Account>()
        val profilesById = linkedMapOf<UUID, Profile>()
        val publishedEvents = mutableListOf<Any>()

        val accountRepo = object : AccountRepository {
            override fun save(account: Account): Account = account.also { accountsById[it.id] = it }
            override fun findById(id: UUID): Account? = accountsById[id]
            override fun findByIdIn(ids: Collection<UUID>): List<Account> = ids.mapNotNull(accountsById::get)
            override fun findByEmail(email: String): Account? = accountsById.values.firstOrNull { it.email == email }
            override fun findBySocialIdentity(provider: AuthProvider, providerUserId: String): Account? =
                accountsById.values.firstOrNull { acc ->
                    acc.credentials.any { it.provider == provider && it.providerId == providerUserId }
                }
        }

        val profileRepo = object : ProfileRepository {
            override fun save(profile: Profile): Profile = profile.also { profilesById[it.id] = it }
            override fun findById(id: UUID): Profile? = profilesById[id]
            override fun findByIdIn(ids: Collection<UUID>): List<Profile> = ids.mapNotNull(profilesById::get)
            override fun existsByDisplayName(displayName: String): Boolean = profilesById.values.any { it.displayName == displayName }
        }

        val tokenRepo = object : RefreshTokenRepository {
            override fun save(token: RefreshToken): RefreshToken = token
            override fun findByTokenHash(tokenHash: String): RefreshToken? = null
            override fun delete(token: RefreshToken) {}
            override fun deleteByAccountId(accountId: UUID) {}
        }

        val codec = object : AccessTokenCodec {
            override fun issue(accountId: UUID, roles: Set<Role>, issuedAt: Instant) =
                IssuedAccessToken("access-$accountId", issuedAt.plusSeconds(900))
            override fun verify(token: String, now: Instant): VerifiedAccessToken? = null
        }

        val clock = Clock.fixed(Instant.parse("2026-12-16T13:00:00Z"), ZoneOffset.UTC)
        val profileService = ProfileService(accountRepo, profileRepo, DisplayNameGenerator(Random(7)))
        val sessionService = SessionService(
            accounts = accountRepo,
            refreshTokens = tokenRepo,
            accessTokens = codec,
            policy = SessionPolicy(Duration.ofDays(7), Duration.ofSeconds(10)),
            clock = clock,
        )
        val publisher = ApplicationEventPublisher { event -> publishedEvents += event }

        val service = SocialLoginService(
            accounts = accountRepo,
            profiles = profileService,
            sessions = sessionService,
            events = publisher,
            signupNotifyPolicy = AdminSignupNotifyPolicy(recipientEmail),
        )
    }

    @Test
    @DisplayName("수신 이메일이 설정된 경우 신규 Google 가입 시 운영자 알림 이벤트를 발행하고 재로그인 시에는 발행하지 않는다")
    fun `notifies admin only on new google signup when configured`() {
        val fixture = Fixture(recipientEmail = "owner@contentria.com")
        val identity = VerifiedSocialIdentity(
            provider = AuthProvider.GOOGLE,
            providerUserId = "google-sub-1",
            email = "friend@gmail.com",
            emailVerified = true,
            pictureUrl = "https://lh3.googleusercontent.com/a/friend=s96-c",
            fullName = "홍길동",
        )

        fixture.service.login(identity)

        val notices = fixture.publishedEvents.filterIsInstance<AccountNoticeRequested>()
        assertThat(notices).hasSize(1)
        val event = notices.single()
        assertThat(event.email).isEqualTo("owner@contentria.com")
        val notice = event.notice as AccountNotice.SocialSignUpOccurred
        assertThat(notice.provider).isEqualTo(AuthProvider.GOOGLE)
        assertThat(notice.memberEmail).isEqualTo("friend@gmail.com")
        assertThat(notice.providerFullName).isEqualTo("홍길동")
        assertThat(notice.displayName).isNotBlank()

        // 재로그인 시에는 신규 가입 알림이 발행되지 않습니다.
        fixture.publishedEvents.clear()
        fixture.service.login(identity)
        assertThat(fixture.publishedEvents).isEmpty()
    }

    @Test
    @DisplayName("수신 이메일이 미설정이면 신규 Google 가입 시 운영자 알림을 발행하지 않는다")
    fun `does not notify admin when recipient email is null`() {
        val fixture = Fixture(recipientEmail = null)
        fixture.service.login(
            VerifiedSocialIdentity(
                provider = AuthProvider.GOOGLE,
                providerUserId = "google-sub-2",
                email = "friend2@gmail.com",
                emailVerified = true,
                fullName = "김철수",
            ),
        )

        assertThat(fixture.publishedEvents).isEmpty()
    }

    @Test
    @DisplayName("기존 이메일 계정에 자동 연동될 때는 신규 가입 알림 대신 기존 계정 연결 알림만 발행한다")
    fun `does not send signup notice on automatic link to existing account`() {
        val fixture = Fixture(recipientEmail = "owner@contentria.com")
        val existing = Account.registerWithPassword("existing@gmail.com", FakePasswordHasher().hash("password123!"))
        fixture.accountRepo.save(existing)
        fixture.profileService.createFor(existing.id)

        fixture.service.login(
            VerifiedSocialIdentity(
                provider = AuthProvider.GOOGLE,
                providerUserId = "google-sub-3",
                email = "existing@gmail.com",
                emailVerified = true,
                fullName = "이영희",
            ),
        )

        val notices = fixture.publishedEvents.filterIsInstance<AccountNoticeRequested>()
        assertThat(notices).hasSize(1)
        assertThat(notices.single().notice).isInstanceOf(AccountNotice.SocialProviderLinked::class.java)
    }
}
