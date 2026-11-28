package com.contentria.interaction.infra.client

import com.contentria.interaction.domain.target.TargetBlog
import com.contentria.interaction.domain.target.TargetPost
import com.contentria.publishing.api.GetBlogReferencesQuery
import com.contentria.publishing.api.GetPostReferencesQuery
import org.springframework.stereotype.Component
import java.util.UUID

/**
 * interaction 컨텍스트에서 publishing 컨텍스트를 참조하는 유일한 변환 계층입니다
 * (docs/contexts/interaction/02-implementation.md, 다른 컨텍스트 호출).
 * 향후 publishing이 별도 서비스로 분리되더라도 이 클래스만 네트워크 호출로 변경됩니다.
 */
@Component
class PublishingClient(
    private val posts: GetPostReferencesQuery,
    private val blogs: GetBlogReferencesQuery,
) {

    /** 독자에게 공개된 게시글이면 반환하고, 초안·비공개이거나 존재하지 않으면 null을 반환합니다. */
    fun publicPost(postId: UUID): TargetPost? = publicPosts(setOf(postId))[postId]

    fun publicPosts(postIds: Set<UUID>): Map<UUID, TargetPost> =
        posts.getPosts(postIds).values.filter { it.isPublic }.associate { it.postId to TargetPost(it.postId, it.blogId, it.ownerId) }

    fun blogBySlug(slug: String): TargetBlog? = blogs.getBlogBySlug(slug)?.let { TargetBlog(it.blogId, it.ownerId, it.slug) }

    fun blogs(blogIds: Set<UUID>): Map<UUID, TargetBlog> =
        if (blogIds.isEmpty()) emptyMap() else blogs.getBlogs(blogIds).mapValues { (_, it) -> TargetBlog(it.blogId, it.ownerId, it.slug) }
}
