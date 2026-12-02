package com.contentria.coffeechat.config

import com.contentria.coffeechat.domain.CoffeeChatSchema
import com.contentria.platform.messaging.OutboxSource
import org.springframework.boot.persistence.autoconfigure.EntityScan
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

/** 호스트 애플리케이션 모듈에 커피챗 엔티티, 유스케이스, 아웃바운드 어댑터를 등록하는 설정입니다. */
@Configuration(proxyBeanMethods = false)
@EntityScan("com.contentria.coffeechat")
@EnableJpaRepositories("com.contentria.coffeechat.application.required")
@ComponentScan("com.contentria.coffeechat.application", "com.contentria.coffeechat.adapter.required")
class CoffeeChatCoreConfiguration {

    /** 릴레이가 커피챗 세션 이벤트를 발행할 수 있도록 `coffeechat.outbox_event` 아웃박스 소스를 등록합니다. */
    @Bean
    fun coffeeChatOutbox() = OutboxSource(CoffeeChatSchema.NAME)
}
