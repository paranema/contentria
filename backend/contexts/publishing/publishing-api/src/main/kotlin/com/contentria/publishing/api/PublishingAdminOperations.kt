package com.contentria.publishing.api

import java.time.Instant
import java.util.UUID

/**
 * 관리자 콘솔에서 전체 블로그·게시글 현황과 목록을 조회하는 공개 포트입니다.
 */
interface GetAdminPublishingQuery {

    /** [publishedSince] 이후 발행된 글 수를 포함한 플랫폼 전체 출판 요약 지표를 반환합니다. */
    fun summary(publishedSince: Instant): PublishingPlatformSummary

    /** 회원 목록 화면에서 각 회원의 소유 블로그 주소를 일괄 표시하기 위해 소유자 ID별로 조회합니다. */
    fun blogsOfOwners(ownerIds: Set<UUID>): Map<UUID, List<AdminBlogSummary>>

    /** 블로그 슬러그·제목 검색어로 전체 개설 블로그 목록을 페이지 단위로 조회합니다. */
    fun listBlogs(query: String?, page: Int, size: Int): AdminBlogPage

    /** 발행·비공개 게시글 목록을 검색어·상태 필터와 함께 페이지 단위로 조회합니다(미발행 개인 초안은 제외). */
    fun listPosts(filter: AdminPostFilter, page: Int, size: Int): AdminPostPage
}

/**
 * 관리자 콘솔에서 약관 위반 게시글 등을 직권 비공개 전환하거나 복구하는 공개 포트입니다.
 */
interface ModeratePostUseCase {
    fun hidePost(postId: UUID): AdminPostItem
    fun republishPost(postId: UUID): AdminPostItem
}

data class PublishingPlatformSummary(
    val totalBlogs: Long,
    val publishedPosts: Long,
    val privatePosts: Long,
    val postsPublishedToday: Long,
)

data class AdminBlogSummary(
    val blogId: UUID,
    val slug: String,
    val title: String,
)

data class AdminBlogItem(
    val blogId: UUID,
    val ownerId: UUID,
    val slug: String,
    val title: String,
    val description: String?,
    val publishedPostCount: Long,
    val privatePostCount: Long,
    val createdAt: Instant,
)

data class AdminBlogPage(
    val items: List<AdminBlogItem>,
    val page: Int,
    val totalItems: Long,
    val totalPages: Int,
)

data class AdminPostFilter(
    val query: String? = null,
    val status: String? = null,
)

data class AdminPostItem(
    val postId: UUID,
    val blogId: UUID,
    val blogSlug: String,
    val blogTitle: String,
    val authorId: UUID,
    val title: String,
    val summary: String,
    val slug: String,
    val status: String,
    val hiddenByAdmin: Boolean,
    val hasVideo: Boolean,
    val publishedAt: Instant?,
    val updatedAt: Instant,
)

data class AdminPostPage(
    val items: List<AdminPostItem>,
    val page: Int,
    val totalItems: Long,
    val totalPages: Int,
)

sealed class PublishingAdminException(val code: String, message: String) : RuntimeException(message) {
    class PostNotFound : PublishingAdminException("POST_NOT_FOUND", "해당 게시글을 찾을 수 없습니다.")
    class InvalidPostState(detail: String) : PublishingAdminException("INVALID_POST_STATE", detail)
    class InvalidFilterOrPage(detail: String) : PublishingAdminException("INVALID_REQUEST", detail)
}
