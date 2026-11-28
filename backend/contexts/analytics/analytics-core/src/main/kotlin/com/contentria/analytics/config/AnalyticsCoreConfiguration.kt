package com.contentria.analytics.config

import org.springframework.boot.persistence.autoconfigure.EntityScan
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

/**
 * 데이터베이스만 필요로 하는 analytics 컨텍스트의 핵심 영속성 및 통계 설정입니다.
 * analytics를 호스팅하는 모든 프로세스(apps/api, apps/batch)에서 로드하며, 호스트가 [java.time.Clock] 빈을 제공합니다.
 * 출판 컨텍스트 조회가 필요한 방문 기록 설정은 [AnalyticsWebConfiguration]에서 담당합니다.
 */
@Configuration(proxyBeanMethods = false)
@EntityScan("com.contentria.analytics")
@EnableJpaRepositories("com.contentria.analytics.domain")
@ComponentScan("com.contentria.analytics.application.statistics", "com.contentria.analytics.infra.persistence")
class AnalyticsCoreConfiguration
