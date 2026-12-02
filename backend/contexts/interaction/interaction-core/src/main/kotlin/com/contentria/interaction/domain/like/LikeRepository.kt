package com.contentria.interaction.domain.like

import com.contentria.interaction.domain.CountRow
import org.springframework.data.repository.Repository
import java.util.UUID

interface LikeRepository : Repository<Like, UUID> {
    fun save(like: Like): Like
    fun existsByAccountIdAndPostId(accountId: UUID, postId: UUID): Boolean
    fun deleteByAccountIdAndPostId(accountId: UUID, postId: UUID)
    fun deleteByPostId(postId: UUID)
    fun deleteByPostIdIn(postIds: Collection<UUID>)

    /** [Like]에 정의된 동명의 네임드 쿼리를 실행합니다. */
    fun countByPosts(postIds: Collection<UUID>): List<CountRow>
    fun findPostsLikedBy(accountId: UUID, postIds: Collection<UUID>): List<UUID>
}
