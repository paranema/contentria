package com.contentria.publishing.application.required

import com.contentria.publishing.domain.post.PostStatus
import java.util.UUID

/** 본문을 제외하고 게시글의 위치와 상태만 조회하는 프로젝션입니다. [com.contentria.publishing.domain.post.Post]의 네임드 쿼리 결과로 채워집니다. */
interface PostTitleRow {
    val postId: UUID
    val blogId: UUID
    val title: String
    val slug: String
}

interface PostReferenceRow {
    val postId: UUID
    val blogId: UUID
    val ownerId: UUID
    val status: PostStatus
    val thumbnailUrl: String?
}
