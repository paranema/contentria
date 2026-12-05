package com.contentria.publishing.application.required

import com.contentria.publishing.domain.post.PostStatus
import java.time.Instant
import java.util.UUID

/** 본문을 제외한 게시글 목록 한 줄의 프로젝션입니다. [com.contentria.publishing.domain.post.Post] 목록 쿼리의 별칭과 이름으로 매핑됩니다. */
interface PostRow {
    val postId: UUID
    val blogSlug: String
    val categoryId: UUID?
    val title: String
    val summary: String
    val status: PostStatus
    val hiddenByAdmin: Boolean
    val publishedAt: Instant?
    val slug: String
    val updatedAt: Instant

    /** 게시글 작성자인 블로그 소유자 ID로, 작성자를 표시하는 화면에서 사용합니다. */
    val authorId: UUID
}

/** [com.contentria.publishing.domain.post.Post]의 공개 게시글 제목 쿼리 별칭과 이름으로 매핑되는 프로젝션입니다. */
interface PublishedTitleRow {
    val postId: UUID
    val blogSlug: String
    val title: String
    val slug: String
}

interface BlogPostCountRow {
    val blogId: UUID
    val publishedCount: Long
    val privateCount: Long
}

interface CategoryPostCountRow {
    val categoryId: UUID
    val postCount: Long
}

interface AdminPostRow {
    val postId: UUID
    val blogId: UUID
    val blogSlug: String
    val blogTitle: String
    val authorId: UUID
    val title: String
    val summary: String
    val slug: String
    val status: PostStatus
    val hiddenByAdmin: Boolean
    val videoId: UUID?
    val publishedAt: Instant?
    val updatedAt: Instant
}
