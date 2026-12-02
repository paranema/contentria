package com.contentria.publishing.application.provided

import java.time.Instant
import java.util.UUID

/**
 * 독자에게 공개된 발행 게시글만 조회하는 포트입니다 (docs/contexts/publishing/01-rules.md, 흐름 4).
 * 임시 저장 글과 비공개 글은 존재하지 않는 글과 동일하게 취급합니다.
 */
interface GetPublishedPostsQuery {

    /**
     * 블로그의 발행 게시글을 최신순으로 조회합니다.
     * [categorySlug]가 지정되면 해당 카테고리의 글을 조회하며, 상위 카테고리인 경우 하위 카테고리의 글까지 포함합니다 (흐름 2, 상위의 글 목록).
     */
    fun inBlog(blogSlug: String, categorySlug: String?, page: Int): PostPage

    /** 홈페이지 노출용으로 전체 블로그의 발행 게시글을 최신순으로 조회합니다. [hasVideo]가 true이면 영상이 첨부된 발행 글만 조회합니다. */
    fun recent(page: Int, hasVideo: Boolean = false): PostPage

    /**
     * ID 목록([postIds]) 중 현재 공개 상태인 게시글의 제목과 주소를 조회합니다.
     * 비공개 전환되거나 삭제된 글은 결과에서 제외됩니다.
     */
    fun titles(postIds: Set<UUID>): List<PublishedTitle>

    /** 현재 슬러그 또는 이전 슬러그([postSlug])로 발행 게시글을 찾으며, 공개된 게시글이 없으면 null을 반환합니다 (글 slug, 옛 slug). */
    fun find(blogSlug: String, postSlug: String): PublishedPostLookup?
}

/** 페이지 단위로 나눈 게시글 목록 결과입니다. [page]는 0부터 시작하며, 빈 목록의 전체 페이지 수는 0입니다. */
data class PostPage(val items: List<PostListItem>, val page: Int, val totalItems: Long, val totalPages: Int) {
    companion object {
        /** 대시보드 글 관리 및 전체 최신 글 조회에서 사용하는 기본 페이지 크기입니다. */
        const val SIZE = 20

        /** 아티클 카드로 렌더링되는 공개 블로그 글 목록에서 사용하는 페이지 크기입니다. */
        const val BLOG_SIZE = 10
    }
}

data class PublishedTitle(val postId: UUID, val blogSlug: String, val title: String, val slug: String)

sealed interface PublishedPostLookup {
    data class Found(val post: PublishedPostView) : PublishedPostLookup

    /** 요청한 슬러그가 이전 슬러그인 경우 현재 슬러그([currentSlug])를 반환하며, 호출자는 영구 리다이렉트로 응답합니다. */
    data class Moved(val blogSlug: String, val currentSlug: String) : PublishedPostLookup
}

data class PublishedPostView(
    val postId: UUID,
    val blogId: UUID,
    val blogSlug: String,
    val categoryId: UUID?,
    val title: String,
    val body: String,
    val summary: String,
    val publishedAt: Instant,
    val slug: String,
    /** [PostListItem.authorId]와 동일한 블로그 소유자 ID입니다. */
    val authorId: UUID,
)
