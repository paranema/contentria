package com.contentria.platform.messaging

import tools.jackson.databind.JsonNode
import java.time.Instant
import java.util.UUID

/**
 * Kafka 토픽을 통해 전달되는 표준 이벤트 봉투입니다 (docs/architecture/03-context-integration.md, 메시지 형식).
 * [payload]는 발행 컨텍스트 `-api` 모듈에 정의된 이벤트 객체를 직렬화한 JSON이며, 해당 [type]과 [version]을 아는 소비자가 읽을 때까지 JSON 노드로 유지됩니다.
 */
data class EventEnvelope(
    val eventId: UUID,
    val type: String,
    val version: Int,
    val occurredAt: Instant,
    val aggregateId: UUID,
    val payload: JsonNode,
) {

    inline fun <reified T : Any> payloadAs(): T = payloadAs(T::class.java)

    fun <T : Any> payloadAs(type: Class<T>): T = MessagingJson.mapper.treeToValue(payload, type)

    fun toJson(): String = MessagingJson.mapper.writeValueAsString(this)

    companion object {
        /** 봉투 형식이 아닌 잘못된 메시지는 Jackson 예외를 던지며, 리스너 에러 핸들러가 재시도 없이 즉시 DLT로 보냅니다. */
        fun parse(json: String): EventEnvelope = MessagingJson.mapper.readValue(json, EventEnvelope::class.java)
    }
}
