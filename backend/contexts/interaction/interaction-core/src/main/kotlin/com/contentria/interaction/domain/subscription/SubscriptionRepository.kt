package com.contentria.interaction.domain.subscription

import com.contentria.interaction.domain.CountRow
import org.springframework.data.repository.Repository
import java.util.UUID

/**
 * 계층형 아키텍처 규칙에 따라 도메인 계층에 두는 Spring Data 마커 리포지토리입니다
 * (docs/architecture/02-context-architecture.md, 리포지토리). 여기에 선언한 메서드만 노출됩니다.
 */
interface SubscriptionRepository : Repository<Subscription, UUID> {
    fun save(subscription: Subscription): Subscription
    fun existsBySubscriberIdAndBlogId(subscriberId: UUID, blogId: UUID): Boolean
    fun deleteBySubscriberIdAndBlogId(subscriberId: UUID, blogId: UUID)
    fun deleteByBlogId(blogId: UUID)
    fun findBySubscriberIdOrderByCreatedAtDesc(subscriberId: UUID): List<Subscription>

    /** [Subscription]에 정의된 동명의 네임드 쿼리를 실행하며, 구독자가 없는 블로그는 결과에서 생략됩니다. */
    fun countByBlogs(blogIds: Collection<UUID>): List<CountRow>
    fun findSubscriberIds(blogId: UUID, after: UUID): List<UUID>
}
