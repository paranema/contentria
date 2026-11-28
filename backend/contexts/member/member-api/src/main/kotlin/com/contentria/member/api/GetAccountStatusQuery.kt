package com.contentria.member.api

import java.util.UUID

/**
 * 계정 활성 여부에 의존하는 다른 컨텍스트를 위해 계정 상태를 조회합니다.
 * 예를 들어 `publishing` 컨텍스트는 활성 상태가 아닌 작성자의 쓰기 요청을 거부합니다 (`docs/strategic/04-context-map.md`).
 *
 * 원격 호출처럼 ID 묶음 단위로 조회하며 (`docs/architecture/03-context-integration.md`),
 * 존재하지 않는 계정 ID는 결과 맵에서 제외됩니다.
 */
interface GetAccountStatusQuery {

    fun get(accountId: UUID): AccountStatusView?

    fun getAll(accountIds: Set<UUID>): Map<UUID, AccountStatusView>
}

data class AccountStatusView(val accountId: UUID, val status: Status) {

    val isActive: Boolean get() = status == Status.ACTIVE

    /** 외부 컨텍스트에 공개되는 계정 상태이며, 도메인 내부 상태 열거형과는 분리되어 있습니다. */
    enum class Status {
        ACTIVE,
        SUSPENDED,

        /** 소유자가 직접 탈퇴하여 종료된 상태입니다. */
        CLOSED,
    }
}
