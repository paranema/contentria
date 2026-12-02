package com.contentria.publishing.application.service

import com.contentria.publishing.api.BlogReference
import com.contentria.publishing.api.GetBlogReferencesQuery
import com.contentria.publishing.api.GetPostOverviewsQuery
import com.contentria.publishing.api.GetPostReferencesQuery
import com.contentria.publishing.api.PostReference
import com.contentria.publishing.api.PostTitle
import com.contentria.publishing.application.required.BlogRepository
import com.contentria.publishing.application.required.PostRepository
import com.contentria.publishing.domain.blog.Blog
import com.contentria.publishing.domain.post.PostStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * 다른 컨텍스트에 블로그 및 게시글 참조 정보를 제공하는 조회 서비스입니다.
 * 향후 네트워크 호출로 분리될 때와 동일하게 호출자 트랜잭션과 분리된 자체 읽기 전용 트랜잭션으로 실행됩니다.
 */
@Service
class ReferenceQueryService(
    private val blogs: BlogRepository,
    private val posts: PostRepository,
) : GetPostReferencesQuery, GetBlogReferencesQuery, GetPostOverviewsQuery {

    @Transactional(readOnly = true)
    override fun getPosts(postIds: Set<UUID>): Map<UUID, PostReference> {
        if (postIds.isEmpty()) return emptyMap()
        return posts.findReferences(postIds).associate {
            it.postId to PostReference(it.postId, it.blogId, it.ownerId, it.status.isPublic, it.thumbnailUrl)
        }
    }

    @Transactional(readOnly = true)
    override fun getBlogBySlug(slug: String): BlogReference? = blogs.findBySlug(slug)?.reference()

    @Transactional(readOnly = true)
    override fun getBlogs(blogIds: Set<UUID>): Map<UUID, BlogReference> =
        if (blogIds.isEmpty()) emptyMap() else blogs.findByIdIn(blogIds).associate { it.id to it.reference() }

    @Transactional(readOnly = true)
    override fun getTitles(postIds: Set<UUID>): Map<UUID, PostTitle> =
        if (postIds.isEmpty()) emptyMap() else posts.findTitles(postIds).associate { it.postId to PostTitle(it.postId, it.blogId, it.title, it.slug) }

    @Transactional(readOnly = true)
    override fun countPublished(blogId: UUID): Long = posts.countByBlogIdAndStatus(blogId, PostStatus.PUBLISHED)

    private fun Blog.reference() = BlogReference(id, slug, ownerId, title)
}
