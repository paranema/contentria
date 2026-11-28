package com.contentria.media.config

import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration

/** 미디어 컨텍스트의 HTTP 엔드포인트를 등록하며, `apps/api`에서 로드됩니다. 모든 엔드포인트는 인증된 회원을 요구합니다. */
@Configuration(proxyBeanMethods = false)
@ComponentScan("com.contentria.media.adapter.provided.web")
class MediaWebConfiguration
