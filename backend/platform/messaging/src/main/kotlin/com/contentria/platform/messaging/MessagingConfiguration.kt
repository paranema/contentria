package com.contentria.platform.messaging

import org.springframework.beans.factory.ObjectProvider
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.listener.CommonErrorHandler
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer
import org.springframework.kafka.listener.DefaultErrorHandler
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.util.backoff.ExponentialBackOff
import tools.jackson.core.JacksonException
import java.time.Clock

/**
 * 프로세스 내 모든 [OutboxSource]를 처리하는 릴레이와 리스너 오류 처리 정책을 구성합니다 (docs/architecture/03-context-integration.md, 소비자와 인박스).
 * 리스너 실패 시 지수 백오프로 재시도한 뒤 데드 레터 토픽(`<topic>-dlt`)으로 격리하여 단일 실패 메시지가 파티션 처리를 가로막지 않도록 합니다.
 * 컨텍스트를 호스팅하는 앱 모듈에서 로드하며, `KafkaTemplate` 제공 및 에러 핸들러 연결은 Spring Boot Kafka 자동 구성을 따릅니다.
 */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
class MessagingConfiguration {

    @Bean
    fun eventSender(kafka: KafkaTemplate<String, String>): EventSender = KafkaEventSender(kafka)

    @Bean
    fun outboxRelay(
        jdbc: JdbcTemplate,
        transactions: TransactionTemplate,
        sender: EventSender,
        sources: ObjectProvider<OutboxSource>,
        clock: Clock,
    ) = OutboxRelay(jdbc, transactions, sender, sources.orderedStream().toList(), clock)

    @Bean
    fun outboxRelayScheduler(relay: OutboxRelay, clock: Clock) = OutboxRelayScheduler(relay, clock)

    @Bean
    fun listenerErrorHandler(kafka: KafkaTemplate<String, String>): CommonErrorHandler {
        val backOff = ExponentialBackOff(1_000, 2.0).apply { maxElapsedTime = 60_000 }
        return DefaultErrorHandler(DeadLetterPublishingRecoverer(kafka), backOff).apply {
            // 봉투 형식이 아닌 메시지는 재시도해도 복구될 수 없으므로 즉시 DLT로 보냅니다.
            addNotRetryableExceptions(JacksonException::class.java)
        }
    }
}
