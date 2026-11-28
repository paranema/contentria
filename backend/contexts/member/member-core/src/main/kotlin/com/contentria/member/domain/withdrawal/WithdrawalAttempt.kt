package com.contentria.member.domain.withdrawal

import com.contentria.member.domain.MemberSchema
import com.contentria.member.domain.verification.EmailCodeAttempt
import com.contentria.shared.id.Ids
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/**
 * 계정 이메일 주소로 발송한 탈퇴 확인 코드를 기다리는 탈퇴 시도입니다.
 * 탈퇴는 되돌릴 수 없으므로 로그인 세션만으로는 계정을 닫지 않고 이메일 소유자의 확인을 거칩니다.
 */
@Entity
@Table(name = "withdrawal_attempts", schema = MemberSchema.NAME)
class WithdrawalAttempt private constructor(id: UUID, accountId: UUID, email: String, code: String, now: Instant) :
    EmailCodeAttempt(id, email, code, now) {

    @Column(name = "account_id", nullable = false, updatable = false)
    val accountId: UUID = accountId

    override fun equals(other: Any?): Boolean =
        this === other || (other is WithdrawalAttempt && id == other.id)

    companion object {
        fun start(accountId: UUID, email: String, code: String, now: Instant) =
            WithdrawalAttempt(Ids.newId(), accountId, email, code, now)
    }
}
