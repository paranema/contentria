package com.contentria.notification.config

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.persistence.autoconfigure.EntityScan
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

/**
 * 호스트 애플리케이션 모듈에 notification 컨텍스트의 핵심 구성을 등록합니다.
 * 호스트는 [java.time.Clock] 빈과 interaction 컨텍스트의 `-api` 포트를 제공해야 합니다.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(NotificationProperties::class)
@EntityScan("com.contentria.notification")
@EnableJpaRepositories("com.contentria.notification.domain")
@ComponentScan("com.contentria.notification.application", "com.contentria.notification.infra")
class NotificationCoreConfiguration
