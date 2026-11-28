package com.contentria.member.application.service

import com.contentria.member.application.provided.MemberUseCaseException
import com.contentria.member.application.required.AccountRepository
import com.contentria.member.domain.account.Account
import com.contentria.member.domain.account.AccountException
import java.util.UUID

/**
 * 계정 변경 유스케이스를 위해 로그인한 활성 계정을 조회합니다.
 * 계정 정지 이후에도 액세스 토큰은 만료 전까지 남아 있을 수 있으므로, 토큰만 신뢰하지 않고 저장된 계정 상태를 직접 확인합니다.
 */
internal fun AccountRepository.loadActive(accountId: UUID): Account {
    val account = findById(accountId) ?: throw MemberUseCaseException.InvalidSession()
    if (!account.status.canAuthenticate) throw AccountException.NotAuthenticatable(account.status)
    return account
}
