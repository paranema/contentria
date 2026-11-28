package com.contentria.platform.messaging

import tools.jackson.databind.DeserializationFeature
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.KotlinModule

/**
 * 메시징 이벤트 직렬화·역직렬화에 사용하는 단일 JSON 매퍼입니다 (docs/architecture/03-context-integration.md, 메시지 형식).
 * Jackson 3 기본값에 따라 시각(`Instant`)은 ISO-8601 문자열로 표현하며, 알 수 없는 필드를 무시하여 발행자가 버전을 올리지 않고도 필드를 추가할 수 있습니다.
 */
internal object MessagingJson {
    val mapper: JsonMapper = JsonMapper.builder()
        .addModule(KotlinModule.Builder().build())
        .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
        .build()
}
