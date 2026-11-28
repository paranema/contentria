package com.contentria.analytics.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("contentria.analytics")
data class AnalyticsProperties(
    /** 최소 32자 이상의 방문자 키 생성용 비밀 키입니다. 변경 시 이후 모든 방문자 키가 달라지며 기본값은 없습니다. */
    val visitorKeySecret: String,
)
