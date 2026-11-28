package com.contentria.publishing.config

import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration

/**
 * 출판 컨텍스트의 HTTP 엔드포인트 설정입니다.
 * apps/api에서 로드되며, 필터 체인을 통해 `/blogs/` 하위 GET 요청은 전체 공개하고 나머지 요청에는 세션을 요구합니다.
 */
@Configuration(proxyBeanMethods = false)
@ComponentScan("com.contentria.publishing.adapter.provided.web")
class PublishingWebConfiguration
