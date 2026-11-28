package com.contentria.interaction.domain.subscription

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
 * 회원의 블로그 구독 애그리거트입니다 (docs/contexts/interaction/01-rules.md, 흐름 1).
 * 사람이 아니라 개별 블로그 단위로 구독하므로 같은 회원의 다른 블로그는 별도로 구독합니다.
 * 블로그 존재 여부와 소유자 확인은 유스케이스가 publishing 컨텍스트에 조회하며, 중복 구독은 유니크 제약으로 방지합니다.
 */
@Entity
@NamedQuery(
    name = "Subscription.countByBlogs",
    query = "select s.blogId as id, count(s) as total from Subscription s where s.blogId in ?1 group by s.blogId",
)
// 이전 페이지의 마지막 구독자 ID 이후부터 ID 오름차순으로 GetSubscribersQuery.PAGE_SIZE만큼 조회합니다.
@NamedQuery(
    name = "Subscription.findSubscriberIds",
    query = "select s.subscriberId from Subscription s where s.blogId = ?1 and s.subscriberId > ?2 order by s.subscriberId limit 1000",
)
@Table(
    name = "subscriptions",
    schema = InteractionSchema.NAME,
    uniqueConstraints = [UniqueConstraint(name = "uq_subscriptions_subscriber_blog", columnNames = ["subscriber_id", "blog_id"])],
)
class Subscription private constructor(id: UUID, subscriberId: UUID, blogId: UUID) : AuditableEntity() {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    @Column(name = "subscriber_id", nullable = false, updatable = false)
    val subscriberId: UUID = subscriberId

    @Column(name = "blog_id", nullable = false, updatable = false)
    val blogId: UUID = blogId

    override fun equals(other: Any?): Boolean =
        this === other || (other is Subscription && id == other.id)

    override fun hashCode(): Int = id.hashCode()

    companion object {
        fun of(subscriberId: UUID, blogId: UUID): Subscription = Subscription(Ids.newId(), subscriberId, blogId)
    }
}
