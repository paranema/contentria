package com.contentria.coffeechat.adapter.required.publishing

import com.contentria.coffeechat.application.required.CoffeeChatBlogPort
import com.contentria.coffeechat.application.required.TargetBlog
import com.contentria.publishing.api.GetBlogReferencesQuery
import com.contentria.publishing.api.GetPostReferencesQuery
import org.springframework.stereotype.Component
import java.util.UUID

/** 출판 컨텍스트의 블로그·게시글 참조 포트를 커피챗 도메인 포트로 번역합니다. */
@Component
class PublishingCoffeeChatBlogAdapter(
    private val blogs: GetBlogReferencesQuery,
    private val posts: GetPostReferencesQuery,
) : CoffeeChatBlogPort {

    override fun findBlogBySlug(slug: String): TargetBlog? =
        blogs.getBlogBySlug(slug)?.let { TargetBlog(it.blogId, it.slug, it.ownerId) }

    override fun isPublishedPostOfBlog(postId: UUID, blogId: UUID): Boolean {
        val post = posts.getPosts(setOf(postId))[postId] ?: return false
        return post.blogId == blogId && post.isPublic
    }
}
