package com.contentria.media.config

import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration

/** 미디어 컨텍스트의 배치 잡 구성을 등록하며, `apps/batch`에서 [MediaCoreConfiguration]과 함께 로드합니다. */
@Configuration(proxyBeanMethods = false)
@ComponentScan("com.contentria.media.adapter.provided.batch")
class MediaBatchConfiguration
