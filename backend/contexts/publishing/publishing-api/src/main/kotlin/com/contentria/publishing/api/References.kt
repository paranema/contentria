package com.contentria.publishing.api

import java.util.UUID

/**
 * 하위 컨텍스트가 게시글 관련 작업을 수행하기 전에 참조하는 게시글 정보 조회 포트입니다 (docs/strategic/04-context-map.md).
 * 원격 호출을 고려하여 ID 묶음 단위로 조회하며, 존재하지 않는 게시글 ID는 결과에서 제외됩니다.
 */
interface GetPostReferencesQuery {
    fun getPosts(postIds: Set<UUID>): Map<UUID, PostReference>
}

/** [isPublic]은 발행된 공개 게시글인 경우에만 true이며, 임시 저장 글과 비공개 글은 false입니다. */
data class PostReference(
    val postId: UUID,
    val blogId: UUID,
    val ownerId: UUID,
    val isPublic: Boolean,
    val thumbnailUrl: String? = null,
)

interface GetBlogReferencesQuery {
    fun getBlogBySlug(slug: String): BlogReference?
    fun getBlogs(blogIds: Set<UUID>): Map<UUID, BlogReference>
}

data class BlogReference(
    val blogId: UUID,
    val slug: String,
    val ownerId: UUID,
    val title: String = "",
)

/**
 * 블로그 대시보드의 인기 글 목록처럼 다른 컨텍스트가 매긴 순위에 게시글 제목과 발행 수를 조합할 때 사용합니다
 * (docs/contexts/analytics/02-implementation.md, 조회 조합).
 * 호출자가 블로그 소유자 권한을 이미 확인했으므로 게시글 상태와 무관하게 조회합니다.
 */
interface GetPostOverviewsQuery {
    /** 존재하지 않거나 이미 삭제된 게시글 ID는 결과에서 제외됩니다. */
    fun getTitles(postIds: Set<UUID>): Map<UUID, PostTitle>

    fun countPublished(blogId: UUID): Long
}

data class PostTitle(val postId: UUID, val blogId: UUID, val title: String, val slug: String)
