package com.contentria.curation.config

import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration

/** curation 컨텍스트의 웹 진입점 설정입니다. apps/api에서 [CurationCoreConfiguration]과 함께 로드됩니다. */
@Configuration(proxyBeanMethods = false)
@ComponentScan("com.contentria.curation.adapter.provided.web")
class CurationWebConfiguration
