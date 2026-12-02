package com.contentria.publishing.application.service

import com.contentria.publishing.application.provided.PostListItem
import com.contentria.publishing.application.provided.PostPage
import com.contentria.publishing.application.provided.PublishingUseCaseException
import com.contentria.publishing.application.required.PostRow

/**
 * 번호 기반 오프셋 페이지네이션 유틸리티입니다 (02-implementation, 목록의 페이지).
 * 임의 페이지로 바로 이동할 수 있도록 키셋 대신 오프셋을 사용하며, 탐색 중 새 글 발행으로 인한 페이지 밀림은 허용합니다.
 */
internal object PostPages {

    /** 일반적인 블로그에 충분하면서 `page * size` 연산 시 정수 오버플로가 발생하지 않는 최대 페이지 번호입니다. */
    private const val LAST_PAGE = 100_000

    fun offsetOf(page: Int, size: Int = PostPage.SIZE): Int {
        if (page !in 0..LAST_PAGE) throw PublishingUseCaseException.InvalidPage()
        return page * size
    }

    fun of(rows: List<PostRow>, page: Int, totalItems: Long, size: Int = PostPage.SIZE): PostPage =
        PostPage(
            items = rows.map {
                PostListItem(
                    postId = it.postId,
                    blogSlug = it.blogSlug,
                    categoryId = it.categoryId,
                    title = it.title,
                    summary = it.summary,
                    status = it.status,
                    hiddenByAdmin = it.hiddenByAdmin,
                    publishedAt = it.publishedAt,
                    slug = it.slug,
                    updatedAt = it.updatedAt,
                    authorId = it.authorId,
                )
            },
            page = page,
            totalItems = totalItems,
            totalPages = ((totalItems + size - 1) / size).toInt(),
        )
}
