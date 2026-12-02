package com.contentria.coffeechat.adapter.required.member

import com.contentria.coffeechat.application.required.CoffeeChatAccountPort
import com.contentria.member.api.GetAccountStatusQuery
import org.springframework.stereotype.Component
import java.util.UUID

/** 회원 컨텍스트의 계정 상태 조회 포트를 커피챗 도메인 포트로 번역합니다. */
@Component
class MemberCoffeeChatAccountAdapter(
    private val accountStatus: GetAccountStatusQuery,
) : CoffeeChatAccountPort {

    override fun isActive(accountId: UUID): Boolean =
        accountStatus.get(accountId)?.isActive == true
}
