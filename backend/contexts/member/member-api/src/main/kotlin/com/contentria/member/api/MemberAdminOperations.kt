package com.contentria.member.api

import java.time.Instant
import java.util.UUID

/**
 * 관리자 콘솔에서 전체 회원 현황과 목록을 조회하는 공개 포트입니다.
 */
interface GetAdminMembersQuery {

    /**
     * 주어진 계정이 현재 활성(`ACTIVE`) 상태이며 `ADMIN` 권한을 보유하고 있는지 실시간으로 확인합니다.
     * 승격 직후 기존 액세스 토큰(최대 15분)을 그대로 사용하는 요청을 허용하고, 권한 해제·정지 직후 기발급 토큰을 즉시 차단하기 위해 사용합니다.
     */
    fun isActiveAdmin(accountId: UUID): Boolean

    /** [recentSince] 이후 신규 가입 수를 포함한 플랫폼 전체 회원 요약 지표를 반환합니다. */
    fun summary(recentSince: Instant): MemberPlatformSummary

    /** 최근 가입한 회원(탈퇴 제외)을 최신순으로 최대 [limit]명 반환합니다. */
    fun recentMembers(limit: Int): List<AdminMemberItem>

    /** 검색어·상태·관리자 여부 조건에 맞는 회원 목록을 페이지 단위로 반환합니다. */
    fun listMembers(filter: AdminMemberFilter, page: Int, size: Int): AdminMemberPage

    /** 게시글·블로그 목록 조합을 위해 주어진 계정 ID들의 표시 이름과 이메일 요약을 일괄 반환합니다. */
    fun profilesOf(accountIds: Set<UUID>): Map<UUID, AdminAccountBrief>
}

/**
 * 관리자 콘솔에서 회원 계정 정지·복구 및 관리자 권한 부여·회수를 수행하는 공개 포트입니다.
 */
interface ManageMemberAccountUseCase {
    fun suspend(actorId: UUID, targetAccountId: UUID): AdminMemberItem
    fun reinstate(actorId: UUID, targetAccountId: UUID): AdminMemberItem
    fun grantAdmin(actorId: UUID, targetAccountId: UUID): AdminMemberItem
    fun revokeAdmin(actorId: UUID, targetAccountId: UUID): AdminMemberItem
}

data class MemberPlatformSummary(
    val totalAccounts: Long,
    val activeAccounts: Long,
    val suspendedAccounts: Long,
    val deletedAccounts: Long,
    val adminAccounts: Long,
    val newAccountsRecent: Long,
)

data class AdminMemberFilter(
    val query: String? = null,
    val status: String? = null,
    val adminOnly: Boolean = false,
)

data class AdminMemberItem(
    val accountId: UUID,
    val email: String,
    val displayName: String,
    val pictureUrl: String?,
    val status: String,
    val roles: Set<String>,
    val providers: Set<String>,
    val seedAdmin: Boolean,
    val createdAt: Instant,
)

data class AdminMemberPage(
    val items: List<AdminMemberItem>,
    val page: Int,
    val totalItems: Long,
    val totalPages: Int,
)

data class AdminAccountBrief(
    val accountId: UUID,
    val email: String,
    val displayName: String,
    val pictureUrl: String?,
    val status: String,
)

sealed class MemberAdminException(val code: String, message: String) : RuntimeException(message) {
    class AccountNotFound : MemberAdminException("ACCOUNT_NOT_FOUND", "해당 계정을 찾을 수 없습니다.")
    class SelfModificationForbidden : MemberAdminException("SELF_MODIFICATION_FORBIDDEN", "본인 계정의 정지 또는 관리자 권한 해제는 수행할 수 없습니다.")
    class SeedAdminProtected : MemberAdminException("SEED_ADMIN_PROTECTED", "최고 관리자 계정은 정지하거나 권한을 해제할 수 없습니다.")
    class InvalidAccountState(detail: String) : MemberAdminException("INVALID_ACCOUNT_STATE", detail)
    class InvalidFilterOrPage(detail: String) : MemberAdminException("INVALID_REQUEST", detail)
}
