package com.contentria.member.application.service

import com.contentria.member.application.required.AccountRepository
import com.contentria.member.application.required.ProfileRepository
import com.contentria.member.domain.account.Account
import com.contentria.member.domain.account.AuthProvider
import com.contentria.member.domain.profile.DisplayNameGenerator
import com.contentria.member.domain.profile.Profile
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.util.Random
import java.util.UUID

class ProfileServicePictureTest {

    private val stored = linkedMapOf<UUID, Profile>()
    private val profiles = object : ProfileRepository {
        override fun save(profile: Profile): Profile = profile.also { stored[it.id] = it }
        override fun findById(id: UUID): Profile? = stored[id]
        override fun findByIdIn(ids: Collection<UUID>): List<Profile> = ids.mapNotNull(stored::get)
        override fun existsByDisplayName(displayName: String): Boolean = stored.values.any { it.displayName == displayName }
    }
    private val accounts = object : AccountRepository {
        override fun save(account: Account): Account = account
        override fun findById(id: UUID): Account? = null
        override fun findByIdIn(ids: Collection<UUID>): List<Account> = emptyList()
        override fun findByEmail(email: String): Account? = null
        override fun findBySocialIdentity(provider: AuthProvider, providerUserId: String): Account? = null
    }
    private val service = ProfileService(accounts, profiles, DisplayNameGenerator(Random(1)))

    @Test
    @DisplayName("신규 프로필 생성 시 유효한 HTTP(S) 이미지는 저장하고 비정상 스킴이나 길이 초과 URL은 무시한다")
    fun `creates profile with valid social picture and ignores invalid ones`() {
        val valid = service.createFor(UUID.randomUUID(), " https://lh3.googleusercontent.com/a/user=s96-c ")
        assertThat(valid.pictureUrl).isEqualTo("https://lh3.googleusercontent.com/a/user=s96-c")

        val nonHttp = service.createFor(UUID.randomUUID(), "javascript:alert(1)")
        assertThat(nonHttp.pictureUrl).isNull()

        val overLimit = service.createFor(UUID.randomUUID(), "https://example.com/" + "a".repeat(Profile.PICTURE_URL_MAX_LENGTH))
        assertThat(overLimit.pictureUrl).isNull()
    }

    @Test
    @DisplayName("기존 프로필에 사진이 비어 있을 때만 소셜 프로필 사진을 채우고 이미 있으면 덮어쓰지 않는다")
    fun `fills picture only when absent`() {
        val accountId = UUID.randomUUID()
        val created = service.createFor(accountId, pictureUrl = null)
        assertThat(created.pictureUrl).isNull()

        service.fillPictureIfAbsent(accountId, "https://lh3.googleusercontent.com/a/first=s96-c")
        assertThat(created.pictureUrl).isEqualTo("https://lh3.googleusercontent.com/a/first=s96-c")

        service.fillPictureIfAbsent(accountId, "https://lh3.googleusercontent.com/a/second=s96-c")
        assertThat(created.pictureUrl).isEqualTo("https://lh3.googleusercontent.com/a/first=s96-c")
    }
}
