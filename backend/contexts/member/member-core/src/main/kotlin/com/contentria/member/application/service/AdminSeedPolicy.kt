package com.contentria.member.application.service

import com.contentria.member.application.required.AccountRepository
import com.contentria.member.domain.account.EmailAddresses
import com.contentria.member.domain.account.Role
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Component
import org.springframework.transaction.support.TransactionTemplate

/**
 * 설정에 지정된 최초 시드 관리자 이메일 집합을 보유하고 보호 여부를 판별합니다.
 */
data class AdminSeedPolicy(val seedEmails: Set<String> = emptySet()) {
    private val normalized: Set<String> =
        seedEmails.mapNotNull { runCatching { EmailAddresses.normalize(it) }.getOrNull() }.toSet()

    fun isSeedAdmin(email: String): Boolean =
        runCatching { EmailAddresses.normalize(email) }.getOrNull() in normalized

    val normalizedEmails: Set<String>
        get() = normalized
}

/**
 * 애플리케이션 기동 시 시드 관리자 이메일로 이미 가입되어 있는 활성 계정에 `ADMIN` 역할을 자동 부여합니다.
 */
@Component
class AdminSeedBootstrap(
    private val accounts: AccountRepository,
    private val seedPolicy: AdminSeedPolicy,
    private val transactions: TransactionTemplate,
) {

    @EventListener(ApplicationReadyEvent::class)
    fun grantSeedAdminsOnStartup() {
        if (seedPolicy.normalizedEmails.isEmpty()) return
        transactions.executeWithoutResult {
            for (email in seedPolicy.normalizedEmails) {
                val account = accounts.findByEmail(email) ?: continue
                if (account.status.canAuthenticate && !account.hasRole(Role.ADMIN)) {
                    account.grant(Role.ADMIN)
                }
            }
        }
    }
}
