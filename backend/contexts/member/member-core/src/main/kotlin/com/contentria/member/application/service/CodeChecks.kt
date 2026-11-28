package com.contentria.member.application.service

import com.contentria.member.application.provided.MemberUseCaseException
import com.contentria.member.application.provided.MemberUseCaseException.VerificationFailed.Reason
import com.contentria.member.domain.verification.CodeVerification
import com.contentria.member.domain.verification.EmailCodeAttempt
import org.springframework.transaction.support.TransactionTemplate

/** 인증 코드 검증 트랜잭션의 실행 결과를 나타냅니다. */
internal sealed interface CodeChecked<out T> {
    class Done<T>(val value: T) : CodeChecked<T>
    class Rejected(val reason: Reason) : CodeChecked<Nothing>
}

/**
 * [block]을 트랜잭션 안에서 실행하고, 트랜잭션이 커밋된 뒤에야 검증 실패 예외를 던집니다.
 *
 * 오입력 횟수는 [block] 내부에서 증가하므로 트랜잭션 안에서 바로 예외를 던지면 실패 횟수까지 롤백되어
 * 5회 실패 제한이 무력화됩니다 (`docs/contexts/member/02-implementation.md`, 실패 횟수).
 */
internal fun <T> TransactionTemplate.runCodeChecked(block: () -> CodeChecked<T>): T =
    when (val outcome = execute { block() }!!) {
        is CodeChecked.Done -> outcome.value
        is CodeChecked.Rejected -> throw MemberUseCaseException.VerificationFailed(outcome.reason)
    }

/**
 * [EmailCodeAttempt.verify] 결과를 반영하여 실패 횟수 증가는 저장하고 만료된 시도는 삭제합니다.
 * 검증에 성공하면 `null`을 반환하며, 이후 호출자가 해당 시도를 소진 처리합니다.
 */
internal fun <A : EmailCodeAttempt> CodeVerification.recordOn(attempt: A, save: (A) -> Unit, delete: (A) -> Unit): Reason? =
    when (this) {
        CodeVerification.VERIFIED -> null
        CodeVerification.MISMATCH -> { save(attempt); Reason.MISMATCH }
        CodeVerification.LOCKED -> { save(attempt); Reason.LOCKED }
        CodeVerification.EXPIRED -> { delete(attempt); Reason.EXPIRED }
    }
