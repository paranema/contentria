package com.contentria.member.application.service

import com.contentria.member.application.required.AccountNotice
import com.contentria.member.application.required.AccountNoticeSender
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionPhase
import org.springframework.transaction.event.TransactionalEventListener

/** 계정 변경 트랜잭션이 커밋된 뒤 계정 소유자에게 발송할 알림 이벤트입니다. */
data class AccountNoticeRequested(val email: String, val notice: AccountNotice)

/**
 * 트랜잭션 커밋 이후 [AccountNoticeRequested] 알림을 발송합니다 (`docs/contexts/member/02-implementation.md`, 이벤트).
 *
 * 인프로세스 이벤트이므로 커밋 직후 프로세스가 중단되면 알림이 유실될 수 있으며, 아웃박스 도입 전까지는 이를 허용합니다.
 * 이미 변경이 커밋된 상태이므로 발송 실패는 로그만 남기고 삼킵니다.
 */
@Component
class AccountNoticeListener(private val sender: AccountNoticeSender) {

    private val log = LoggerFactory.getLogger(javaClass)

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun on(event: AccountNoticeRequested) {
        try {
            sender.send(event.email, event.notice)
        } catch (e: RuntimeException) {
            // 예외 메시지에 이메일 주소가 포함될 수 있으므로 예외 클래스 이름만 기록합니다 (docs/conventions/logging.md).
            log.warn("Account notice {} was not sent: {}", event.notice::class.simpleName, e.javaClass.name)
        }
    }
}
