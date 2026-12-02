package com.contentria.member.api

import java.util.UUID

/**
 * 화면 조합 계층이나 알림 메일 본문 생성에서 회원 공개 프로필(표시 이름, 프로필 사진)을 일괄 조회하는 공개 포트입니다.
 * 이메일 등 비공개 계정 정보는 포함하지 않습니다.
 */
interface GetMemberProfilesQuery {
    fun getProfiles(accountIds: Set<UUID>): Map<UUID, MemberProfileSummary>
}

data class MemberProfileSummary(
    val accountId: UUID,
    val displayName: String,
    val pictureUrl: String?,
)
