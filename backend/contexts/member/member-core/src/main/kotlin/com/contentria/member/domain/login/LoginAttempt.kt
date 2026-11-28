package com.contentria.member.domain.login

import com.contentria.member.domain.MemberSchema
import com.contentria.member.domain.verification.EmailCodeAttempt
import com.contentria.shared.id.Ids
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/**
 * 계정 이메일 주소로 로그인 인증 코드를 발송한 뒤 확인을 기다리는 코드 로그인 시도입니다 (`docs/contexts/member/01-rules.md`, 흐름 6).
 *
 * 계정 ID 대신 이메일 주소를 보관하며, 코드 확인 시점에 해당 주소로 계정을 다시 조회합니다.
 * 따라서 코드 발송 이후 이메일이 변경되었거나 탈퇴로 익명화된 계정에는 이전 주소로 보낸 코드로 로그인할 수 없습니다.
 */
@Entity
@Table(name = "login_attempts", schema = MemberSchema.NAME)
class LoginAttempt private constructor(id: UUID, email: String, code: String, now: Instant) :
    EmailCodeAttempt(id, email, code, now) {

    override fun equals(other: Any?): Boolean =
        this === other || (other is LoginAttempt && id == other.id)

    companion object {
        fun start(email: String, code: String, now: Instant) = LoginAttempt(Ids.newId(), email, code, now)
    }
}
