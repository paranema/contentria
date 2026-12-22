package com.contentria.curation.config

import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration

/** curation 컨텍스트의 배치 잡 설정입니다. apps/batch에서 [CurationCoreConfiguration]과 함께 로드됩니다. */
@Configuration(proxyBeanMethods = false)
@ComponentScan("com.contentria.curation.adapter.provided.batch")
class CurationBatchConfiguration
