package com.contentria.app.api

import org.apache.kafka.clients.consumer.ConsumerConfig
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.apache.kafka.clients.consumer.KafkaConsumer
import org.apache.kafka.clients.producer.KafkaProducer
import org.apache.kafka.clients.producer.ProducerConfig
import org.apache.kafka.clients.producer.ProducerRecord
import org.apache.kafka.common.serialization.StringDeserializer
import org.apache.kafka.common.serialization.StringSerializer
import java.time.Duration
import java.util.UUID

/** 테스트용 Kafka에 메시지를 직접 읽고 쓰며 비동기 컨슈머 처리를 대기하는 유틸리티입니다. */
object TestKafka {

    val TIMEOUT: Duration = Duration.ofSeconds(30)

    /** 제한 시간 내에 [condition]이 참이 될 때까지 주기적으로 확인합니다. */
    fun eventually(condition: () -> Boolean) {
        val deadline = System.nanoTime() + TIMEOUT.toNanos()
        while (!condition()) {
            check(System.nanoTime() < deadline) { "Not within $TIMEOUT" }
            Thread.sleep(100)
        }
    }

    /** [topic]의 처음부터 읽어 [matches] 조건을 만족하는 첫 메시지의 값을 반환합니다. */
    fun read(topic: String, matches: (ConsumerRecord<String, String>) -> Boolean): String {
        val config = mapOf<String, Any>(
            ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG to ApiTestEnvironment.kafka.bootstrapServers,
            ConsumerConfig.GROUP_ID_CONFIG to "test-${UUID.randomUUID()}",
            ConsumerConfig.AUTO_OFFSET_RESET_CONFIG to "earliest",
        )
        KafkaConsumer(config, StringDeserializer(), StringDeserializer()).use { consumer ->
            consumer.subscribe(listOf(topic))
            val deadline = System.nanoTime() + TIMEOUT.toNanos()
            while (System.nanoTime() < deadline) {
                consumer.poll(Duration.ofMillis(500)).firstOrNull(matches)?.let { return it.value() }
            }
        }
        error("No such message on $topic within $TIMEOUT")
    }

    fun produce(topic: String, key: String, value: String) {
        val config = mapOf<String, Any>(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG to ApiTestEnvironment.kafka.bootstrapServers)
        KafkaProducer(config, StringSerializer(), StringSerializer()).use { it.send(ProducerRecord(topic, key, value)).get() }
    }
}
