package com.contentria.app.api.composition.blog

import com.contentria.coffeechat.api.HasActiveBlogCoffeeChatsQuery
import com.contentria.publishing.api.BlogDeletionException
import com.contentria.publishing.api.DeleteOwnBlogUseCase
import com.contentria.publishing.api.GetBlogReferencesQuery
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/**
 * 소유자 본인의 블로그 삭제 요청을 처리하는 조합 컨트롤러입니다.
 * 출판과 커피챗 컨텍스트 간 순환 의존을 두지 않기 위해 진입점에서 활성 커피챗 존재 여부를 먼저 확인한 뒤 삭제를 위임합니다.
 */
@RestController
@RequestMapping("/me/blogs")
class BlogDeletionController(
    private val blogs: GetBlogReferencesQuery,
    private val coffeeChats: HasActiveBlogCoffeeChatsQuery,
    private val deleteOwnBlog: DeleteOwnBlogUseCase,
) {

    @DeleteMapping("/{blogSlug}")
    fun delete(
        @AuthenticationPrincipal accountId: UUID,
        @PathVariable blogSlug: String,
    ): ResponseEntity<Any> {
        val blog = blogs.getBlogBySlug(blogSlug)
            ?: return error(HttpStatus.NOT_FOUND, "BLOG_NOT_FOUND", "No blog has this address.")
        if (blog.ownerId != accountId) {
            return error(HttpStatus.FORBIDDEN, "NOT_BLOG_OWNER", "Only the blog's owner can delete it.")
        }
        if (coffeeChats.hasActiveSessionsForBlog(blog.blogId)) {
            return error(
                HttpStatus.CONFLICT,
                "ACTIVE_COFFEE_CHAT_EXISTS",
                "Complete active coffee chat sessions before deleting the blog.",
            )
        }
        deleteOwnBlog.deleteOwnBlog(accountId, blogSlug)
        return ResponseEntity.noContent().build()
    }

    @ExceptionHandler(BlogDeletionException::class)
    fun handleBlogDeletion(ex: BlogDeletionException): ResponseEntity<Any> = when (ex) {
        is BlogDeletionException.BloggerNotActive ->
            error(HttpStatus.FORBIDDEN, ex.code, ex.message ?: "This account cannot write.")
        is BlogDeletionException.BlogNotFound ->
            error(HttpStatus.NOT_FOUND, ex.code, ex.message ?: "No blog has this address.")
        is BlogDeletionException.NotBlogOwner ->
            error(HttpStatus.FORBIDDEN, ex.code, ex.message ?: "Only the blog's owner can delete it.")
    }

    private fun error(status: HttpStatus, code: String, message: String): ResponseEntity<Any> =
        ResponseEntity.status(status).body(BlogDeletionError(code, message))

    data class BlogDeletionError(val code: String, val message: String)
}
