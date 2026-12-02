package com.contentria.coffeechat.adapter.required.realtime

import com.contentria.coffeechat.application.provided.CoffeeChatMessageView
import com.contentria.coffeechat.application.required.CoffeeChatRealtimePort
import org.springframework.context.SmartLifecycle
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import java.time.Duration
import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * 로그인한 회원별로 연결된 SSE 스트림(`SseEmitter`)을 관리하고 커피챗 실시간 이벤트를 전달합니다.
 * 프록시 유휴 연결 종료를 방지하기 위해 25초 주기로 주석 heartbeat를 전송합니다.
 */
@Component
class CoffeeChatSseBroker : CoffeeChatRealtimePort, SmartLifecycle {

    @Volatile
    private var running = false

    private val emitters = ConcurrentHashMap<UUID, CopyOnWriteArrayList<SseEmitter>>()
    private val sequence = AtomicLong(0)
    private val heartbeatExecutor = Executors.newSingleThreadScheduledExecutor { runnable ->
        Thread(runnable, "coffeechat-sse-heartbeat").apply { isDaemon = true }
    }

    init {
        heartbeatExecutor.scheduleAtFixedRate(::sendHeartbeats, HEARTBEAT_SECONDS, HEARTBEAT_SECONDS, TimeUnit.SECONDS)
    }

    fun subscribe(accountId: UUID): SseEmitter {
        val emitter = SseEmitter(STREAM_TIMEOUT_MILLIS)
        val list = emitters.computeIfAbsent(accountId) { CopyOnWriteArrayList() }
        list.add(emitter)

        val cleanup = Runnable {
            list.remove(emitter)
            if (list.isEmpty()) emitters.remove(accountId, list)
        }
        emitter.onCompletion(cleanup)
        emitter.onTimeout {
            cleanup.run()
            emitter.complete()
        }
        emitter.onError { cleanup.run() }

        try {
            emitter.send(
                SseEmitter.event()
                    .id(nextEventId())
                    .name("connected")
                    .data(mapOf("connectedAt" to Instant.now().toString()), MediaType.APPLICATION_JSON),
            )
        } catch (_: Exception) {
            cleanup.run()
        }
        return emitter
    }

    override fun publishSessionUpdated(recipients: Set<UUID>, sessionId: UUID, status: String) {
        broadcast(
            recipients = recipients,
            eventName = "session.updated",
            payload = mapOf("sessionId" to sessionId, "status" to status),
        )
    }

    override fun publishMessageCreated(recipients: Set<UUID>, message: CoffeeChatMessageView) {
        broadcast(
            recipients = recipients,
            eventName = "message.created",
            payload = message,
        )
    }

    override fun publishSessionRead(recipients: Set<UUID>, sessionId: UUID, readerId: UUID, readAt: Instant) {
        broadcast(
            recipients = recipients,
            eventName = "session.read",
            payload = mapOf("sessionId" to sessionId, "readerId" to readerId, "readAt" to readAt),
        )
    }

    private fun broadcast(recipients: Set<UUID>, eventName: String, payload: Any) {
        val id = nextEventId()
        recipients.forEach { recipientId ->
            val list = emitters[recipientId] ?: return@forEach
            val dead = mutableListOf<SseEmitter>()
            for (emitter in list) {
                try {
                    emitter.send(
                        SseEmitter.event()
                            .id(id)
                            .name(eventName)
                            .data(payload, MediaType.APPLICATION_JSON),
                    )
                } catch (_: Exception) {
                    dead.add(emitter)
                }
            }
            if (dead.isNotEmpty()) {
                list.removeAll(dead)
                if (list.isEmpty()) emitters.remove(recipientId, list)
            }
        }
    }

    private fun sendHeartbeats() {
        emitters.forEach { (accountId, list) ->
            val dead = mutableListOf<SseEmitter>()
            for (emitter in list) {
                try {
                    emitter.send(SseEmitter.event().comment("heartbeat"))
                } catch (_: Exception) {
                    dead.add(emitter)
                }
            }
            if (dead.isNotEmpty()) {
                list.removeAll(dead)
                if (list.isEmpty()) emitters.remove(accountId, list)
            }
        }
    }

    private fun nextEventId(): String = sequence.incrementAndGet().toString()

    override fun start() {
        running = true
    }

    override fun stop() {
        running = false
        heartbeatExecutor.shutdownNow()
        emitters.values.flatten().forEach {
            runCatching { it.complete() }
        }
        emitters.clear()
    }

    override fun isRunning(): Boolean = running

    /** Tomcat 우아한 종료 단계보다 먼저 실행되어 열려 있는 SSE 연결을 정리합니다. */
    override fun getPhase(): Int = Int.MAX_VALUE

    private companion object {
        const val HEARTBEAT_SECONDS = 25L
        val STREAM_TIMEOUT_MILLIS: Long = Duration.ofMinutes(30).toMillis()
    }
}
