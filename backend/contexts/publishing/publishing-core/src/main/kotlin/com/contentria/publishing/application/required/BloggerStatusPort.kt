package com.contentria.publishing.application.required

import java.util.UUID

/**
 * 블로거의 글 작성 가능 여부를 확인하는 포트입니다 (docs/contexts/publishing/01-rules.md, 전제 6).
 * 출판 컨텍스트의 언어로 정의되며, 실제 응답 주체가 회원 컨텍스트라는 사실은 알지 못합니다.
 */
interface BloggerStatusPort {

    /** 계정이 활성 상태가 아니거나 존재하지 않는 계정이면 false를 반환합니다. */
    fun canPublish(bloggerId: UUID): Boolean
}
