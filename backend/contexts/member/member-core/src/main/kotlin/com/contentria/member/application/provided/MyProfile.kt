package com.contentria.member.application.provided

import java.util.UUID

interface GetMyProfileQuery {
    fun get(accountId: UUID): MyProfile
}

interface RenameProfileUseCase {
    fun rename(accountId: UUID, displayName: String): MyProfile
}

interface ChangeProfilePictureUseCase {
    /** 프로필 이미지를 변경하거나 `null`(또는 공백)을 전달해 기본 이미지로 초기화합니다. */
    fun changePicture(accountId: UUID, pictureUrl: String?): MyProfile
}

/**
 * 게시글이나 댓글 작성자를 표시하는 화면을 위해 회원 공개 프로필을 일괄 조회합니다.
 */
interface GetPublicProfilesQuery {
    /** [accountIds] 중 존재하는 프로필 목록을 순서 보장 없이 반환합니다. */
    fun get(accountIds: Set<UUID>): List<PublicProfile>
}

/** 외부에 공개되는 회원 프로필로, 이메일 주소·계정 상태·권한은 포함하지 않습니다. */
data class PublicProfile(
    val accountId: UUID,
    val displayName: String,
    val pictureUrl: String?,
)

/** 계정 소유자 본인에게만 보이는 프로필로, 이메일 주소와 부여된 권한 목록을 포함합니다. */
data class MyProfile(
    val accountId: UUID,
    val email: String,
    val displayName: String,
    val pictureUrl: String?,
    val roles: Set<String> = emptySet(),
)
