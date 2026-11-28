package com.contentria.interaction.domain.target

import java.util.UUID

/**
 * interaction 컨텍스트가 바라보는 게시글 정보입니다.
 * 공개된 게시글만 대상이 되며, 그 외 상태의 게시글은 변환 계층에서 제외됩니다 (01-rules 전제 4).
 */
data class TargetPost(val postId: UUID, val blogId: UUID, val ownerId: UUID)

/** interaction 컨텍스트가 바라보는 블로그 정보이며, [slug]는 목록 링크 생성을 위한 현재 주소입니다. */
data class TargetBlog(val blogId: UUID, val ownerId: UUID, val slug: String)
