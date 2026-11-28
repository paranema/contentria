package com.contentria.notification.config

import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableScheduling

/** 하루 한 번 만료된 알림을 정리하는 스케줄러를 활성화하며, apps/api에서 로드됩니다. */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ComponentScan("com.contentria.notification.presentation.scheduling")
class NotificationSchedulingConfiguration
