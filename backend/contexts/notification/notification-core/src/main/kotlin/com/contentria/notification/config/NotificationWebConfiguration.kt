package com.contentria.notification.config

import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration

/** notification 컨텍스트의 HTTP 엔드포인트를 등록하며, 모든 요청은 로그인한 회원을 필요로 합니다. */
@Configuration(proxyBeanMethods = false)
@ComponentScan("com.contentria.notification.presentation.web")
class NotificationWebConfiguration
