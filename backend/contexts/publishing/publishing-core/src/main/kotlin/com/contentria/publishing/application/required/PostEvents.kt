package com.contentria.publishing.application.required

import com.contentria.publishing.api.event.PostDeleted
import com.contentria.publishing.api.event.PostPublished

/**
 * 다른 컨텍스트에 전파할 게시글 이벤트를 기록하는 포트입니다 (docs/contexts/publishing/02-implementation.md, 이벤트).
 * 상태 변경과 동일한 트랜잭션 안에서 기록되므로 트랜잭션이 롤백되면 이벤트도 함께 취소됩니다.
 */
interface PostEvents {
    fun published(event: PostPublished)
    fun deleted(event: PostDeleted)
}
