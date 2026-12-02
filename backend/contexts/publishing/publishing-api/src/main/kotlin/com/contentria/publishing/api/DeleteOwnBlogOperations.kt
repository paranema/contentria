package com.contentria.publishing.api

import java.util.UUID

/**
 * 로그인한 회원이 본인 소유의 블로그와 하위 카테고리·게시글을 영구 삭제하는 공개 포트입니다.
 * 진입점(`apps/api/composition`)에서 커피챗 활성 세션 여부 등을 먼저 확인한 뒤 호출합니다.
 */
interface DeleteOwnBlogUseCase {
    fun deleteOwnBlog(requesterId: UUID, blogSlug: String)
}

sealed class BlogDeletionException(val code: String, message: String) : RuntimeException(message) {
    class BloggerNotActive : BlogDeletionException("ACCOUNT_NOT_ACTIVE", "This account cannot write.")
    class BlogNotFound : BlogDeletionException("BLOG_NOT_FOUND", "No blog has this address.")
    class NotBlogOwner : BlogDeletionException("NOT_BLOG_OWNER", "Only the blog's owner can delete it.")
}
