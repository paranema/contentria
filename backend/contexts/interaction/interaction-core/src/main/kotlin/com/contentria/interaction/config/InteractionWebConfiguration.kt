package com.contentria.interaction.config

import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration

/** interaction 컨텍스트의 HTTP 엔드포인트를 등록하며, apps/api에서 로드됩니다. */
@Configuration(proxyBeanMethods = false)
@ComponentScan("com.contentria.interaction.presentation.web")
class InteractionWebConfiguration
