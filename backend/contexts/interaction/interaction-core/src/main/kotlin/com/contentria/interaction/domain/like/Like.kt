package com.contentria.interaction.domain.like

import com.contentria.interaction.domain.InteractionSchema
import com.contentria.shared.id.Ids
import com.contentria.shared.persistence.AuditableEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.NamedQuery
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.util.UUID

/**
 * 회원이 게시글에 남긴 좋아요 애그리거트입니다 (docs/contexts/interaction/01-rules.md, 흐름 2).
 * 유니크 제약으로 회원·게시글당 하나만 허용하며, 추후 블로그 단위 집계를 위해 블로그 ID를 함께 보관합니다 (02-implementation, 애그리거트 경계).
 */
@Entity
@NamedQuery(
    name = "Like.countByPosts",
    query = "select l.postId as id, count(l) as total from Like l where l.postId in ?1 group by l.postId",
)
@NamedQuery(
    name = "Like.findPostsLikedBy",
    query = "select l.postId from Like l where l.accountId = ?1 and l.postId in ?2",
)
@Table(
    name = "likes",
    schema = InteractionSchema.NAME,
    uniqueConstraints = [UniqueConstraint(name = "uq_likes_account_post", columnNames = ["account_id", "post_id"])],
)
class Like private constructor(id: UUID, accountId: UUID, postId: UUID, blogId: UUID) : AuditableEntity() {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    @Column(name = "account_id", nullable = false, updatable = false)
    val accountId: UUID = accountId

    @Column(name = "post_id", nullable = false, updatable = false)
    val postId: UUID = postId

    @Column(name = "blog_id", nullable = false, updatable = false)
    val blogId: UUID = blogId

    override fun equals(other: Any?): Boolean =
        this === other || (other is Like && id == other.id)

    override fun hashCode(): Int = id.hashCode()

    companion object {
        fun of(accountId: UUID, postId: UUID, blogId: UUID): Like = Like(Ids.newId(), accountId, postId, blogId)
    }
}
