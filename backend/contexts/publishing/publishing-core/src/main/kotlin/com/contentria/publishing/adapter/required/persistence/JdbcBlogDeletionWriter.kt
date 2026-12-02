package com.contentria.publishing.adapter.required.persistence

import com.contentria.publishing.application.required.BlogDeletionWriter
import com.contentria.publishing.application.required.LockedBlogTarget
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import java.util.UUID

/**
 * JPA 엔티티 대량 적재 없이 블로그 하위 데이터를 외래키 제약 역순(`post_slugs -> posts -> categories -> category_trees -> blogs`)으로 삭제합니다.
 */
@Component
class JdbcBlogDeletionWriter(private val jdbc: JdbcTemplate) : BlogDeletionWriter {

    override fun lockBySlug(slug: String): LockedBlogTarget? =
        jdbc.query(
            "SELECT id, owner_id FROM publishing.blogs WHERE slug = ? FOR UPDATE",
            { rs, _ ->
                LockedBlogTarget(
                    blogId = rs.getObject("id", UUID::class.java),
                    ownerId = rs.getObject("owner_id", UUID::class.java),
                )
            },
            slug,
        ).firstOrNull()

    override fun deleteBlogAndChildren(blogId: UUID): List<UUID> {
        val postIds = jdbc.query(
            "SELECT id FROM publishing.posts WHERE blog_id = ?",
            { rs, _ -> rs.getObject("id", UUID::class.java) },
            blogId,
        )
        jdbc.update("DELETE FROM publishing.post_slugs WHERE blog_id = ?", blogId)
        jdbc.update("DELETE FROM publishing.posts WHERE blog_id = ?", blogId)
        jdbc.update("DELETE FROM publishing.categories WHERE tree_id = ?", blogId)
        jdbc.update("DELETE FROM publishing.category_trees WHERE id = ?", blogId)
        jdbc.update("DELETE FROM publishing.blogs WHERE id = ?", blogId)
        return postIds
    }
}
