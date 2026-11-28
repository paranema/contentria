package com.contentria.platform.messaging

import org.springframework.kafka.core.KafkaTemplate
import java.time.Duration
import java.util.concurrent.TimeUnit

/** 브로커에 단일 메시지를 전송하고 브로커 수신이 확인되면 반환하며, 실패 시 예외를 던집니다. */
fun interface EventSender {
    fun send(topic: String, key: String, value: String)
}

class KafkaEventSender(
    private val kafka: KafkaTemplate<String, String>,
    private val timeout: Duration = Duration.ofSeconds(10),
) : EventSender {

    override fun send(topic: String, key: String, value: String) {
        kafka.send(topic, key, value).get(timeout.toMillis(), TimeUnit.MILLISECONDS)
    }
}
