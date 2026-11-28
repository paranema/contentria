package com.contentria.interaction.infra.client

import com.contentria.member.api.GetAccountStatusQuery
import org.springframework.stereotype.Component
import java.util.UUID

/** member 컨텍스트 호출을 변환하는 클라이언트입니다. 존재하지 않거나 비활성 상태인 계정은 상호작용할 수 없습니다 (01-rules 전제 4). */
@Component
class MemberClient(private val accountStatus: GetAccountStatusQuery) {

    fun canInteract(accountId: UUID): Boolean = accountStatus.get(accountId)?.isActive == true
}
