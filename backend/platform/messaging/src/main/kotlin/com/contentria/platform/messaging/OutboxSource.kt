package com.contentria.platform.messaging

/**
 * 릴레이가 비워야 할 컨텍스트별 `<schema>.outbox_event` 대상을 나타냅니다.
 * 이벤트를 발행하는 각 컨텍스트는 자신의 코어 설정에서 이 객체를 빈으로 등록합니다.
 */
data class OutboxSource(val schema: String) {
    init {
        require(Regex("^[a-z][a-z_]*$").matches(schema)) { "Not a schema name: $schema" }
    }
}
