package com.contentria.publishing.domain.post

import com.contentria.publishing.domain.PublishingSchema
import com.contentria.shared.id.Ids
import com.contentria.shared.persistence.AuditableEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.util.UUID

/**
 * 현재 슬러그를 포함하여 게시글이 보유했던 슬러그 이력 엔티티로, [Post]에 속합니다.
 *
 * `(blog_id, slug)` 단일 고유 제약 조건으로 블로그 내 모든 게시글의 현재 및 이전 슬러그 중복을 방지하기 위해 블로그 ID를 함께 보관합니다 (02-implementation, DB 제약).
 */
@Entity
@Table(
    name = "post_slugs",
    schema = PublishingSchema.NAME,
    uniqueConstraints = [UniqueConstraint(name = "uq_post_slugs_blog_slug", columnNames = ["blog_id", "slug"])],
)
class PostSlug internal constructor(
    post: Post,
    value: String,
) : AuditableEntity() {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = Ids.newId()

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id", nullable = false, updatable = false)
    internal val post: Post = post

    @Column(name = "blog_id", nullable = false, updatable = false)
    val blogId: UUID = post.blogId

    @Column(name = "slug", nullable = false, updatable = false, length = Post.SLUG_MAX_LENGTH)
    val value: String = value

    override fun equals(other: Any?): Boolean =
        this === other || (other is PostSlug && id == other.id)

    override fun hashCode(): Int = id.hashCode()
}
