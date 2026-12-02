package com.contentria.coffeechat.config

import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration

/** 커피챗 REST 및 SSE 컨트롤러를 등록하는 웹 채널 설정입니다. */
@Configuration(proxyBeanMethods = false)
@ComponentScan("com.contentria.coffeechat.adapter.provided.web")
class CoffeeChatWebConfiguration
