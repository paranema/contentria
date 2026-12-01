package com.contentria.member.application.service

import com.contentria.member.api.AdminAccountBrief
import com.contentria.member.api.AdminMemberFilter
import com.contentria.member.api.AdminMemberItem
import com.contentria.member.api.AdminMemberPage
import com.contentria.member.api.GetAdminMembersQuery
import com.contentria.member.api.ManageMemberAccountUseCase
import com.contentria.member.api.MemberAdminException
import com.contentria.member.api.MemberPlatformSummary
import com.contentria.member.application.required.AccountRepository
import com.contentria.member.application.required.AdminAccountQueryRepository
import com.contentria.member.application.required.ProfileRepository
import com.contentria.member.domain.account.Account
import com.contentria.member.domain.account.AccountStatus
import com.contentria.member.domain.account.Role
import com.contentria.member.domain.profile.Profile
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.Locale
import java.util.UUID

/**
 * 관리자 콘솔의 회원 현황 조회와 계정 상태·권한 제어를 수행합니다.
 */
@Service
class MemberAdminService(
    private val accounts: AccountRepository,
    private val adminQueries: AdminAccountQueryRepository,
    private val profiles: ProfileRepository,
    private val sessions: SessionService,
    private val seedPolicy: AdminSeedPolicy,
) : GetAdminMembersQuery, ManageMemberAccountUseCase {

    @Transactional(readOnly = true)
    override fun isActiveAdmin(accountId: UUID): Boolean {
        val account = accounts.findById(accountId) ?: return false
        return account.status == AccountStatus.ACTIVE &&
            (account.hasRole(Role.ADMIN) || seedPolicy.isSeedAdmin(account.email))
    }

    @Transactional(readOnly = true)
    override fun summary(recentSince: Instant): MemberPlatformSummary = MemberPlatformSummary(
        totalAccounts = adminQueries.count(),
        activeAccounts = adminQueries.countByStatus(AccountStatus.ACTIVE),
        suspendedAccounts = adminQueries.countByStatus(AccountStatus.SUSPENDED),
        deletedAccounts = adminQueries.countByStatus(AccountStatus.DELETED),
        adminAccounts = adminQueries.countActiveByRole(Role.ADMIN),
        newAccountsRecent = adminQueries.countByCreatedAtGreaterThanEqualAndStatusNot(recentSince, AccountStatus.DELETED),
    )

    @Transactional(readOnly = true)
    override fun recentMembers(limit: Int): List<AdminMemberItem> {
        val safeLimit = limit.coerceIn(1, MAX_PAGE_SIZE)
        val rows = adminQueries.findForAdmin(
            pattern = "%",
            statuses = listOf(AccountStatus.ACTIVE, AccountStatus.SUSPENDED),
            limit = safeLimit,
            offset = 0,
        )
        return toItems(rows)
    }

    @Transactional(readOnly = true)
    override fun listMembers(filter: AdminMemberFilter, page: Int, size: Int): AdminMemberPage {
        if (page < 0) throw MemberAdminException.InvalidFilterOrPage("페이지 번호는 0 이상이어야 합니다.")
        val safeSize = size.coerceIn(1, MAX_PAGE_SIZE)
        val offset = Math.multiplyExact(page, safeSize)

        val statuses = parseStatuses(filter.status)
        val pattern = likePattern(filter.query)

        val (rows, totalItems) = if (filter.adminOnly) {
            adminQueries.findAdminsForAdmin(pattern, statuses, Role.ADMIN, safeSize, offset) to
                adminQueries.countAdminsForAdmin(pattern, statuses, Role.ADMIN)
        } else {
            adminQueries.findForAdmin(pattern, statuses, safeSize, offset) to
                adminQueries.countForAdmin(pattern, statuses)
        }

        val totalPages = if (totalItems == 0L) 0 else ((totalItems + safeSize - 1) / safeSize).toInt()
        return AdminMemberPage(
            items = toItems(rows),
            page = page,
            totalItems = totalItems,
            totalPages = totalPages,
        )
    }

    @Transactional(readOnly = true)
    override fun profilesOf(accountIds: Set<UUID>): Map<UUID, AdminAccountBrief> {
        if (accountIds.isEmpty()) return emptyMap()
        val accountList = accounts.findByIdIn(accountIds)
        val profileById = profiles.findByIdIn(accountIds).associateBy { it.id }
        return accountList.associate { account ->
            val profile = profileById[account.id]
            account.id to AdminAccountBrief(
                accountId = account.id,
                email = account.email,
                displayName = profile?.displayName ?: "알 수 없음",
                pictureUrl = profile?.pictureUrl,
                status = account.status.name,
            )
        }
    }

    @Transactional
    override fun suspend(actorId: UUID, targetAccountId: UUID): AdminMemberItem {
        if (actorId == targetAccountId) throw MemberAdminException.SelfModificationForbidden()
        val account = accounts.findById(targetAccountId) ?: throw MemberAdminException.AccountNotFound()
        if (account.status == AccountStatus.DELETED) {
            throw MemberAdminException.InvalidAccountState("탈퇴한 계정은 정지할 수 없습니다.")
        }
        if (seedPolicy.isSeedAdmin(account.email)) {
            throw MemberAdminException.SeedAdminProtected()
        }
        if (account.status != AccountStatus.SUSPENDED) {
            account.suspend()
            sessions.endAllFor(account.id)
        }
        return toItem(account, profiles.findById(account.id))
    }

    @Transactional
    override fun reinstate(actorId: UUID, targetAccountId: UUID): AdminMemberItem {
        val account = accounts.findById(targetAccountId) ?: throw MemberAdminException.AccountNotFound()
        if (account.status == AccountStatus.DELETED) {
            throw MemberAdminException.InvalidAccountState("탈퇴한 계정은 복구할 수 없습니다.")
        }
        if (account.status == AccountStatus.SUSPENDED) {
            account.reinstate()
        }
        return toItem(account, profiles.findById(account.id))
    }

    @Transactional
    override fun grantAdmin(actorId: UUID, targetAccountId: UUID): AdminMemberItem {
        val account = accounts.findById(targetAccountId) ?: throw MemberAdminException.AccountNotFound()
        if (account.status != AccountStatus.ACTIVE) {
            throw MemberAdminException.InvalidAccountState("활성 상태인 계정에만 관리자 권한을 부여할 수 있습니다.")
        }
        account.grant(Role.ADMIN)
        return toItem(account, profiles.findById(account.id))
    }

    @Transactional
    override fun revokeAdmin(actorId: UUID, targetAccountId: UUID): AdminMemberItem {
        if (actorId == targetAccountId) throw MemberAdminException.SelfModificationForbidden()
        val account = accounts.findById(targetAccountId) ?: throw MemberAdminException.AccountNotFound()
        if (account.status == AccountStatus.DELETED) {
            throw MemberAdminException.InvalidAccountState("탈퇴한 계정의 권한은 변경할 수 없습니다.")
        }
        if (seedPolicy.isSeedAdmin(account.email)) {
            throw MemberAdminException.SeedAdminProtected()
        }
        if (account.hasRole(Role.ADMIN)) {
            account.revoke(Role.ADMIN)
            sessions.endAllFor(account.id)
        }
        return toItem(account, profiles.findById(account.id))
    }

    private fun parseStatuses(rawStatus: String?): List<AccountStatus> {
        val trimmed = rawStatus?.trim()?.takeIf { it.isNotEmpty() } ?: return AccountStatus.entries
        val parsed = AccountStatus.entries.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
            ?: throw MemberAdminException.InvalidFilterOrPage("지원하지 않는 계정 상태 필터입니다: $trimmed")
        return listOf(parsed)
    }

    private fun likePattern(rawQuery: String?): String {
        val q = rawQuery?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() } ?: return "%"
        val escaped = q.replace("%", "\\%").replace("_", "\\_")
        return "%$escaped%"
    }

    private fun toItems(rows: List<Account>): List<AdminMemberItem> {
        if (rows.isEmpty()) return emptyList()
        val profileById = profiles.findByIdIn(rows.map { it.id }).associateBy { it.id }
        return rows.map { account -> toItem(account, profileById[account.id]) }
    }

    private fun toItem(account: Account, profile: Profile?): AdminMemberItem = AdminMemberItem(
        accountId = account.id,
        email = account.email,
        displayName = profile?.displayName ?: "알 수 없음",
        pictureUrl = profile?.pictureUrl,
        status = account.status.name,
        roles = account.roles.map { it.name }.toSet(),
        providers = account.credentials.map { it.provider.name }.toSet(),
        seedAdmin = seedPolicy.isSeedAdmin(account.email),
        createdAt = account.createdAt,
    )

    private companion object {
        const val MAX_PAGE_SIZE = 50
    }
}
