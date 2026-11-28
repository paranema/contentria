package com.contentria.publishing.config

import com.contentria.platform.messaging.OutboxSource
import com.contentria.publishing.domain.PublishingSchema
import org.springframework.boot.persistence.autoconfigure.EntityScan
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

/**
 * 호스트 애플리케이션 모듈에 출판 컨텍스트의 엔티티, 유스케이스, 아웃바운드 어댑터를 등록하는 설정입니다.
 * 인바운드 채널은 별도의 설정 클래스로 분리됩니다.
 *
 * 호스트 애플리케이션은 [java.time.Clock] 빈과 회원 컨텍스트의 `-api` 포트를 제공해야 합니다.
 */
@Configuration(proxyBeanMethods = false)
@EntityScan("com.contentria.publishing")
@EnableJpaRepositories("com.contentria.publishing.application.required")
@ComponentScan("com.contentria.publishing.application", "com.contentria.publishing.adapter.required")
class PublishingCoreConfiguration {

    /** 릴레이가 PostPublished 및 PostDeleted 이벤트를 발행할 수 있도록 `publishing.outbox_event` 아웃박스 소스를 등록합니다. */
    @Bean
    fun publishingOutbox() = OutboxSource(PublishingSchema.NAME)
}
