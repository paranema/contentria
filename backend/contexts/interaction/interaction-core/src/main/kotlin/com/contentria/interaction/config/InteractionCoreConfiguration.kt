package com.contentria.interaction.config

import com.contentria.interaction.domain.InteractionSchema
import com.contentria.platform.messaging.OutboxSource
import org.springframework.boot.persistence.autoconfigure.EntityScan
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

/**
 * 호스트 애플리케이션 모듈에 interaction 컨텍스트의 핵심 구성을 등록합니다.
 * 호스트는 [java.time.Clock] 빈과 member·publishing 컨텍스트의 `-api` 포트를 제공해야 합니다.
 */
@Configuration(proxyBeanMethods = false)
@EntityScan("com.contentria.interaction")
@EnableJpaRepositories("com.contentria.interaction.domain")
@ComponentScan("com.contentria.interaction.application", "com.contentria.interaction.infra")
class InteractionCoreConfiguration {

    /** 아웃박스 릴레이가 `interaction.outbox_event` 테이블을 폴링하도록 데이터 소스를 등록합니다. */
    @Bean
    fun interactionOutbox() = OutboxSource(InteractionSchema.NAME)
}
