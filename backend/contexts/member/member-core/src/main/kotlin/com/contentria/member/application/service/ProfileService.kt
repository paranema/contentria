package com.contentria.member.application.service

import com.contentria.member.api.GetMemberProfilesQuery
import com.contentria.member.api.MemberProfileSummary
import com.contentria.member.application.provided.ChangeProfilePictureUseCase
import com.contentria.member.application.provided.GetMyProfileQuery
import com.contentria.member.application.provided.GetPublicProfilesQuery
import com.contentria.member.application.provided.MemberUseCaseException
import com.contentria.member.application.provided.MyProfile
import com.contentria.member.application.provided.PublicProfile
import com.contentria.member.application.provided.RenameProfileUseCase
import com.contentria.member.application.required.AccountRepository
import com.contentria.member.application.required.ProfilePictureAttachments
import com.contentria.member.application.required.ProfileRepository
import com.contentria.member.domain.profile.DisplayNameGenerator
import com.contentria.member.domain.profile.Profile
import com.contentria.member.domain.profile.ProfileException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/** 회원 프로필 생성·조회·수정을 처리하는 서비스입니다. */
@Service
class ProfileService(
    private val accounts: AccountRepository,
    private val profiles: ProfileRepository,
    private val displayNames: DisplayNameGenerator,
    private val pictureAttachments: ProfilePictureAttachments = ProfilePictureAttachments { _, _ -> },
) : GetMyProfileQuery, RenameProfileUseCase, ChangeProfilePictureUseCase, GetPublicProfilesQuery, GetMemberProfilesQuery {

    /**
     * 소셜 공급자의 이름은 실명일 수 있으므로 소셜 가입을 포함한 모든 신규 회원에게 자동 생성된 표시 이름을 부여합니다.
     *
     * 저장 전에 중복 여부를 확인해 충돌 시 새 후보로 재시도합니다. 약 560만 개의 조합 중 동시 가입 두 건이 같은 이름을 뽑으면
     * 늦은 쪽이 DB 유일성 제약조건으로 실패하며, 발생 확률이 매우 낮으므로 별도 재시도 없이 이를 허용합니다.
     */
    fun createFor(accountId: UUID, pictureUrl: String? = null): Profile {
        val initialPicture = usableSocialPicture(pictureUrl)
        repeat(MAX_NAME_ATTEMPTS) {
            val candidate = displayNames.generate()
            if (!profiles.existsByDisplayName(candidate)) {
                return profiles.save(Profile.create(accountId, candidate, initialPicture))
            }
        }
        error("No free display name after $MAX_NAME_ATTEMPTS attempts")
    }

    /** 기존 프로필에 사진이 아직 없을 때만 소셜 공급자가 제공한 프로필 이미지 URL을 채워 넣습니다. */
    fun fillPictureIfAbsent(accountId: UUID, pictureUrl: String?) {
        val candidate = usableSocialPicture(pictureUrl) ?: return
        val profile = profiles.findById(accountId) ?: return
        if (profile.pictureUrl == null) {
            profile.changePicture(candidate)
        }
    }

    @Transactional(readOnly = true)
    override fun get(accountId: UUID): MyProfile = load(accountId)

    @Transactional(readOnly = true)
    override fun get(accountIds: Set<UUID>): List<PublicProfile> =
        if (accountIds.isEmpty()) emptyList()
        else profiles.findByIdIn(accountIds).map { PublicProfile(it.accountId, it.displayName, it.pictureUrl) }

    @Transactional(readOnly = true)
    override fun getProfiles(accountIds: Set<UUID>): Map<UUID, MemberProfileSummary> =
        if (accountIds.isEmpty()) emptyMap()
        else profiles.findByIdIn(accountIds).associate {
            it.accountId to MemberProfileSummary(it.accountId, it.displayName, it.pictureUrl)
        }

    @Transactional
    override fun rename(accountId: UUID, displayName: String): MyProfile {
        val profile = profiles.findById(accountId) ?: error("Account $accountId has no profile")

        // 엔티티를 먼저 수정하면 아래 조회 시점에 변경분이 플러시되어 자기 자신이 중복으로 조회되므로, 변경 전에 중복 여부를 확인합니다.
        val requested = displayName.trim()
        if (requested != profile.displayName && profiles.existsByDisplayName(requested)) {
            throw MemberUseCaseException.DisplayNameTaken()
        }
        profile.rename(displayName)
        return load(accountId)
    }

    @Transactional
    override fun changePicture(accountId: UUID, pictureUrl: String?): MyProfile {
        val profile = profiles.findById(accountId) ?: error("Account $accountId has no profile")
        val normalized = pictureUrl?.trim()?.takeIf { it.isNotEmpty() }
        if (normalized != null && !normalized.startsWith("https://") && !normalized.startsWith("http://")) {
            throw ProfileException.InvalidPictureUrl(normalized.length)
        }
        profile.changePicture(normalized)
        pictureAttachments.sync(accountId, profile.pictureUrl)
        return load(accountId)
    }

    private fun load(accountId: UUID): MyProfile {
        val account = accounts.findById(accountId) ?: error("Unknown account $accountId")
        val profile = profiles.findById(accountId) ?: error("Account $accountId has no profile")
        return MyProfile(
            accountId = account.id,
            email = account.email,
            displayName = profile.displayName,
            pictureUrl = profile.pictureUrl,
            roles = account.roles.map { it.name }.toSet(),
        )
    }

    /** 외부 공급자가 비정상적이거나 허용 길이를 넘는 URL을 반환하더라도 로그인 자체가 실패하지 않도록 유효한 HTTP(S) URL만 채택합니다. */
    private fun usableSocialPicture(raw: String?): String? =
        raw?.trim()?.takeIf {
            it.length <= Profile.PICTURE_URL_MAX_LENGTH &&
                (it.startsWith("https://") || it.startsWith("http://"))
        }

    private companion object {
        const val MAX_NAME_ATTEMPTS = 5
    }
}
