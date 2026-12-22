package com.contentria.curation.config

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.persistence.autoconfigure.EntityScan
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

/** 호스트 애플리케이션(apps/api, apps/batch)에 curation 엔티티, 유스케이스, 아웃바운드 어댑터를 등록하는 설정입니다. */
@Configuration(proxyBeanMethods = false)
@EntityScan("com.contentria.curation")
@EnableJpaRepositories("com.contentria.curation.application.required")
@ComponentScan("com.contentria.curation.application", "com.contentria.curation.adapter.required")
@EnableConfigurationProperties(CurationProperties::class)
class CurationCoreConfiguration
