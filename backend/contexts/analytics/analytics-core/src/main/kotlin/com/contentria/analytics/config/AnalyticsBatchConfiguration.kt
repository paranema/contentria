package com.contentria.analytics.config

import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration

/** analytics 컨텍스트의 배치 잡 설정입니다. apps/batch에서 [AnalyticsCoreConfiguration]과 함께 로드됩니다. */
@Configuration(proxyBeanMethods = false)
@ComponentScan("com.contentria.analytics.presentation.batch")
class AnalyticsBatchConfiguration
