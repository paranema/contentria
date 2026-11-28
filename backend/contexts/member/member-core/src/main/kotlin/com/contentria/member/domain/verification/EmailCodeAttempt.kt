package com.contentria.member.domain.verification

import com.contentria.member.domain.Sha256
import com.contentria.member.domain.account.EmailAddresses
import com.contentria.shared.persistence.AuditableEntity
import jakarta.persistence.Column
import jakarta.persistence.Id
import jakarta.persistence.MappedSuperclass
import java.time.Duration
import java.time.Instant
import java.util.UUID

/**
 * 이메일 주소로 발송한 인증 코드의 확인을 기다리는 시도의 공통 상위 클래스입니다.
 *
 * 회원가입과 코드 로그인 모두 동일한 규칙(10분 유효, 5회 오입력 시 잠금, 재발송 시 기존 코드 무효화,
 * 요청자만 검증 가능, 코드 해시만 저장)을 따릅니다 (`docs/contexts/member/01-rules.md`, 흐름 6).
 * 목적마다 별도 테이블을 사용하므로 한 용도로 시작된 시도를 다른 용도로 완료할 수 없습니다.
 *
 * 요청자에게 반환된 [id]를 코드와 함께 제출해야 검증할 수 있으므로 코드를 요청한 주체만 완료할 수 있습니다.
 */
@MappedSuperclass
abstract class EmailCodeAttempt protected constructor(
    id: UUID,
    email: String,
    code: String,
    now: Instant,
) : AuditableEntity() {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    @Column(name = "email", nullable = false, updatable = false, length = EmailAddresses.MAX_LENGTH)
    val email: String = EmailAddresses.normalize(email)

    /** [id]를 솔트(salt)로 섞어 해시한 값이며, 코드 원문은 저장하지 않습니다. */
    @Column(name = "code_hash", nullable = false, updatable = false, length = 64)
    private val codeHash: String = hash(id, code)

    @Column(name = "failed_attempts", nullable = false)
    var failedAttempts: Int = 0
        protected set

    @Column(name = "expires_at", nullable = false, updatable = false)
    val expiresAt: Instant = now.plus(VALIDITY)

    /**
     * 예외를 던지면 트랜잭션 롤백으로 오입력 횟수가 유실되므로,
     * 호출자가 실패 횟수를 먼저 저장한 뒤 실패를 알릴 수 있도록 결과 열거형을 반환합니다.
     */
    fun verify(code: String, now: Instant): CodeVerification = when {
        !now.isBefore(expiresAt) -> CodeVerification.EXPIRED
        failedAttempts >= MAX_FAILED_ATTEMPTS -> CodeVerification.LOCKED
        hash(id, code) != codeHash -> {
            failedAttempts++
            if (failedAttempts >= MAX_FAILED_ATTEMPTS) CodeVerification.LOCKED else CodeVerification.MISMATCH
        }
        else -> CodeVerification.VERIFIED
    }

    override fun hashCode(): Int = id.hashCode()

    companion object {

        const val MAX_FAILED_ATTEMPTS = 5

        val VALIDITY: Duration = Duration.ofMinutes(10)

        private fun hash(id: UUID, code: String): String = Sha256.hex("$id:$code")
    }
}
