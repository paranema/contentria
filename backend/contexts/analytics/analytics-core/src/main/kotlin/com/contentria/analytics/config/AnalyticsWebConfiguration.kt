package com.contentria.analytics.config

import com.contentria.analytics.application.visit.VisitorKeys
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration

/**
 * HTTP를 통한 방문 기록 기능 전반을 구성하는 웹 설정입니다 (docs/contexts/analytics/01-rules.md, 흐름 1).
 * 방문은 웹으로만 유입되므로 관련 유스케이스와 출판 컨텍스트 연동 계층을 함께 등록합니다.
 * apps/api에서 [AnalyticsCoreConfiguration]과 함께 로드되며, 호스트가 출판 컨텍스트의 `-api` 포트와
 * `contentria.analytics.visitor-key-secret` 설정 및 방문 엔드포인트 접근 허용을 제공합니다.
 */
@Configuration(proxyBeanMethods = false)
@ComponentScan(
    "com.contentria.analytics.presentation.web",
    "com.contentria.analytics.application.visit",
    "com.contentria.analytics.infra.client",
)
@EnableConfigurationProperties(AnalyticsProperties::class)
class AnalyticsWebConfiguration {

    @Bean
    fun analyticsVisitorKeys(properties: AnalyticsProperties) = VisitorKeys(properties.visitorKeySecret)
}
