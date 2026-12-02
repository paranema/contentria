package com.contentria.publishing.api.event

import java.time.Instant
import java.util.UUID

/** 토픽 이름 규칙은 `<context>.<aggregate>`입니다 (docs/architecture/03-context-integration.md, 토픽). */
object PublishingTopics {
    const val BLOG = "publishing.blog"
    const val POST = "publishing.post"
}

/**
 * 블로그와 하위 카테고리·게시글·슬러그 이력이 영구 삭제되었음을 알리는 이벤트입니다.
 * interaction 컨텍스트에서 구독·댓글·좋아요를 정리하고, coffeechat 컨텍스트에서 설정 삭제 및 대기 신청 취소를 처리합니다.
 */
data class BlogDeleted(
    val blogId: UUID,
    val ownerId: UUID,
    val postIds: List<UUID>,
    val deletedAt: Instant,
) {
    companion object {
        const val TYPE = "BlogDeleted"
        const val VERSION = 1
    }
}

/**
 * 게시글이 최초로 발행되었음을 알리는 이벤트입니다 (docs/contexts/publishing/01-rules.md, 발행 알림).
 * 비공개 게시글의 재발행은 해당하지 않으며, 소비자가 출판 컨텍스트에 블로그 소유자를 다시 묻지 않도록 소유자 ID를 함께 전달합니다.
 */
data class PostPublished(val postId: UUID, val blogId: UUID, val ownerId: UUID, val publishedAt: Instant) {
    companion object {
        const val TYPE = "PostPublished"
        const val VERSION = 1
    }
}

/** 게시글과 연결된 슬러그가 삭제되었음을 알리는 이벤트입니다. interaction 컨텍스트에서 해당 게시글의 댓글과 좋아요를 정리합니다. */
data class PostDeleted(val postId: UUID, val blogId: UUID) {
    companion object {
        const val TYPE = "PostDeleted"
        const val VERSION = 1
    }
}
