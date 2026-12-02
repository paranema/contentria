package com.contentria.member.application.service

import com.contentria.member.api.MemberMailMessage
import com.contentria.member.api.SendMemberMailUseCase
import com.contentria.member.application.required.AccountRepository
import com.contentria.member.application.required.TransactionalMailSender
import com.contentria.member.domain.account.AccountStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * 타 컨텍스트에 이메일 주소를 노출하지 않고 활성(`ACTIVE`) 회원에게 트랜잭션 안내 이메일을 발송합니다.
 * 정지되었거나 탈퇴한 계정은 발송 대상에서 제외합니다.
 */
@Service
class MemberMailDeliveryService(
    private val accounts: AccountRepository,
    private val mailSender: TransactionalMailSender,
) : SendMemberMailUseCase {

    @Transactional(readOnly = true)
    override fun sendIfActive(recipientAccountId: UUID, mail: MemberMailMessage) {
        val account = accounts.findById(recipientAccountId) ?: return
        if (account.status != AccountStatus.ACTIVE) return
        mailSender.send(account.email, mail)
    }
}
