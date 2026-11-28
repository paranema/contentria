package com.contentria.member.application.service

import com.contentria.member.api.AccountStatusView
import com.contentria.member.api.GetAccountStatusQuery
import com.contentria.member.application.required.AccountRepository
import com.contentria.member.domain.account.AccountStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * 다른 컨텍스트에 계정 상태를 제공하는 조회 서비스입니다.
 * 향후 네트워크 호출로 분리될 때와 동일하게 동작하도록 자체 읽기 전용 트랜잭션에서 실행됩니다.
 */
@Service
class AccountStatusQueryService(private val accounts: AccountRepository) : GetAccountStatusQuery {

    @Transactional(readOnly = true)
    override fun get(accountId: UUID): AccountStatusView? =
        accounts.findById(accountId)?.let { AccountStatusView(it.id, it.status.published()) }

    @Transactional(readOnly = true)
    override fun getAll(accountIds: Set<UUID>): Map<UUID, AccountStatusView> {
        if (accountIds.isEmpty()) return emptyMap()
        return accounts.findByIdIn(accountIds).associate { it.id to AccountStatusView(it.id, it.status.published()) }
    }

    private fun AccountStatus.published(): AccountStatusView.Status = when (this) {
        AccountStatus.ACTIVE -> AccountStatusView.Status.ACTIVE
        AccountStatus.SUSPENDED -> AccountStatusView.Status.SUSPENDED
        AccountStatus.DELETED -> AccountStatusView.Status.CLOSED
    }
}
