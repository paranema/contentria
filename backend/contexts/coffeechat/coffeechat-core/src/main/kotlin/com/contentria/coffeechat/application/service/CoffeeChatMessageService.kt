package com.contentria.coffeechat.application.service

import com.contentria.coffeechat.application.provided.CoffeeChatMessagePage
import com.contentria.coffeechat.application.provided.CoffeeChatMessageView
import com.contentria.coffeechat.application.provided.CoffeeChatUseCaseException
import com.contentria.coffeechat.application.provided.GetCoffeeChatMessagesQuery
import com.contentria.coffeechat.application.provided.SendCoffeeChatMessageUseCase
import com.contentria.coffeechat.application.required.CoffeeChatAccountPort
import com.contentria.coffeechat.application.required.CoffeeChatMessageRepository
import com.contentria.coffeechat.application.required.CoffeeChatRealtimePort
import com.contentria.coffeechat.application.required.CoffeeChatSessionRepository
import com.contentria.coffeechat.domain.message.CoffeeChatMessage
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionOperations
import java.time.Clock
import java.util.UUID

/** 커피챗 대화방 메시지 조회와 신규 메시지 전송을 처리합니다. */
@Service
class CoffeeChatMessageService(
    private val sessions: CoffeeChatSessionRepository,
    private val messages: CoffeeChatMessageRepository,
    private val accounts: CoffeeChatAccountPort,
    private val realtime: CoffeeChatRealtimePort,
    private val transactions: TransactionOperations,
    private val clock: Clock,
) : GetCoffeeChatMessagesQuery, SendCoffeeChatMessageUseCase {

    @Transactional(readOnly = true)
    override fun page(accountId: UUID, sessionId: UUID, cursor: String?): CoffeeChatMessagePage {
        val session = sessions.findById(sessionId)?.takeIf { it.isParticipant(accountId) }
            ?: throw CoffeeChatUseCaseException.SessionNotFound()
        val after = CoffeeChatCursor.decodeOrInitial(cursor)
        val rows = messages.findPageForSession(session.id, after.at, after.id)
        val shown = rows.take(CoffeeChatMessagePage.SIZE)
        val next = if (rows.size > CoffeeChatMessagePage.SIZE) {
            shown.last().let { CoffeeChatCursor(it.createdAt, it.id).encode() }
        } else {
            null
        }
        return CoffeeChatMessagePage(shown.map(CoffeeChatMessageView::of), next)
    }

    override fun send(accountId: UUID, sessionId: UUID, body: String): CoffeeChatMessageView {
        if (!accounts.isActive(accountId)) throw CoffeeChatUseCaseException.AccountNotActive()

        val (recipients, view) = transactions.execute {
            val now = clock.instant()
            val session = sessions.findById(sessionId)?.takeIf { it.isParticipant(accountId) }
                ?: throw CoffeeChatUseCaseException.SessionNotFound()
            val message = messages.save(CoffeeChatMessage.text(session.id, accountId, body, now))
            session.onMessageSent(accountId, message.body, now)
            setOf(session.hostId, session.guestId) to CoffeeChatMessageView.of(message)
        }!!

        realtime.publishMessageCreated(recipients, view)
        return view
    }
}
