package com.contentria.analytics.domain.target

import java.util.UUID

/** analytics 컨텍스트 관점의 블로그 정보입니다. 소유자 본인의 방문을 제외하기 위해 소유자 ID만 보관합니다. */
data class TargetBlog(val blogId: UUID, val ownerId: UUID)

/** 독자에게 공개된 게시글과 소속 블로그 정보입니다. 임시 저장 글과 비공개 글은 대상이 되지 않습니다. */
data class TargetPost(val postId: UUID, val blogId: UUID)
