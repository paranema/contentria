package com.contentria.member.domain.emailchange

import com.contentria.member.domain.MemberSchema
import com.contentria.member.domain.verification.CodeVerification
import com.contentria.member.domain.verification.EmailCodeAttempt
import com.contentria.shared.id.Ids
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/**
 * 소유자 재확인을 위해 현재 주소로 보낸 코드와 새 주소 증명을 위해 새 주소로 보낸 코드를 모두 기다리는 이메일 변경 시도입니다
 * (`docs/contexts/member/01-rules.md`, 흐름 4, 이메일 변경). 두 코드가 모두 확인되기 전까지 계정 이메일은 유지됩니다.
 *
 * [email]에는 새 주소가 저장되며, 두 코드를 하나의 값으로 결합해 검증하므로 코드 쌍이 틀리면 실패 횟수가 1회 증가하고 5회 제한도 쌍 단위로 적용됩니다.
 */
@Entity
@Table(name = "email_change_attempts", schema = MemberSchema.NAME)
class EmailChangeAttempt private constructor(
    id: UUID,
    accountId: UUID,
    newEmail: String,
    currentAddressCode: String,
    newAddressCode: String,
    now: Instant,
) : EmailCodeAttempt(id, newEmail, currentAddressCode + newAddressCode, now) {

    @Column(name = "account_id", nullable = false, updatable = false)
    val accountId: UUID = accountId

    fun verify(currentAddressCode: String, newAddressCode: String, now: Instant): CodeVerification =
        verify(currentAddressCode + newAddressCode, now)

    override fun equals(other: Any?): Boolean =
        this === other || (other is EmailChangeAttempt && id == other.id)

    companion object {
        fun start(accountId: UUID, newEmail: String, currentAddressCode: String, newAddressCode: String, now: Instant) =
            EmailChangeAttempt(Ids.newId(), accountId, newEmail, currentAddressCode, newAddressCode, now)
    }
}
