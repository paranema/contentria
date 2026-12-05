package com.contentria.notification.domain.push

import org.springframework.data.repository.Repository
import java.util.UUID

interface PushTokenRepository : Repository<PushToken, UUID> {
    fun save(pushToken: PushToken): PushToken
    fun findByToken(token: String): PushToken?
    fun findAllByAccountIdIn(accountIds: Collection<UUID>): List<PushToken>
    fun deleteByAccountIdAndToken(accountId: UUID, token: String)
    fun deleteAllByTokenIn(tokens: Collection<String>)
}
