package com.contentria.member.domain.signup

import com.contentria.member.domain.MemberSchema
import com.contentria.member.domain.verification.EmailCodeAttempt
import com.contentria.shared.id.Ids
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/**
 * 인증 코드를 발송하고 코드 확인을 기다리는 로컬 이메일 회원가입 시도입니다.
 *
 * 아직 계정이 존재하지 않으며 계정 불변식과도 무관하므로 Account 애그리거트에 속하지 않습니다 (`docs/contexts/member/02-implementation.md`, 애그리거트 경계).
 * 비밀번호 등 사용자 입력값은 담지 않고 이메일 주소와 코드 해시만 보관합니다 (`docs/contexts/member/01-rules.md`, 가입 시도에 사용자 입력 미보관).
 */
@Entity
@Table(name = "signup_attempts", schema = MemberSchema.NAME)
class SignUpAttempt private constructor(id: UUID, email: String, code: String, now: Instant) :
    EmailCodeAttempt(id, email, code, now) {

    override fun equals(other: Any?): Boolean =
        this === other || (other is SignUpAttempt && id == other.id)

    companion object {
        fun start(email: String, code: String, now: Instant) = SignUpAttempt(Ids.newId(), email, code, now)
    }
}
