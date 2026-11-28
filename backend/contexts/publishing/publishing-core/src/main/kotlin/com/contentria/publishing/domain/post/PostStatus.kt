package com.contentria.publishing.domain.post

/** 게시글의 공개 상태입니다 (docs/contexts/publishing/01-rules.md, 흐름 4). */
enum class PostStatus {

    /** 아직 발행된 적 없는 임시 저장 상태입니다. 소유자만 볼 수 있으며 제목이 바뀌면 슬러그도 함께 바뀝니다. */
    DRAFT,

    PUBLISHED,

    /** 발행된 후 다시 비공개로 전환된 상태입니다. 소유자만 볼 수 있습니다. */
    PRIVATE;

    val isPublic: Boolean get() = this == PUBLISHED
}
