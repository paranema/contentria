package com.contentria.coffeechat.config

import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableScheduling

/** 미응답 커피챗 신청 자동 만료 스케줄러를 등록하는 설정입니다. */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ComponentScan("com.contentria.coffeechat.adapter.provided.scheduling")
class CoffeeChatSchedulingConfiguration
