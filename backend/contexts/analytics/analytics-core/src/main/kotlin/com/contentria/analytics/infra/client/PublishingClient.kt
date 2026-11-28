package com.contentria.analytics.infra.client

import com.contentria.analytics.domain.target.TargetBlog
import com.contentria.analytics.domain.target.TargetPost
import com.contentria.publishing.api.GetBlogReferencesQuery
import com.contentria.publishing.api.GetPostReferencesQuery
import org.springframework.stereotype.Component
import java.util.UUID

/**
 * 출판 컨텍스트와의 연동을 담당하는 변환 계층으로, analytics에서 출판 컨텍스트를 참조하는 유일한 지점입니다
 * (docs/contexts/analytics/02-implementation.md, 다른 컨텍스트 호출).
 * 향후 출판 컨텍스트가 별도 서비스로 분리되면 이 클래스만 변경되며, 응답이 없으면 대상이 없는 것으로 간주해 방문 기록을 버립니다.
 *
 * 동일 프로세스 내 interaction 컨텍스트에도 동명의 클래스가 존재하므로 빈 이름을 구분합니다.
 */
@Component("analyticsPublishingClient")
class PublishingClient(
    private val blogs: GetBlogReferencesQuery,
    private val posts: GetPostReferencesQuery,
) {

    fun blog(blogId: UUID): TargetBlog? = blogs.getBlogs(setOf(blogId))[blogId]?.let { TargetBlog(it.blogId, it.ownerId) }

    /** 독자가 볼 수 있는 공개 게시글을 반환하며, 임시 저장 글이나 비공개 글 또는 존재하지 않는 글이면 null을 반환합니다. */
    fun publicPost(postId: UUID): TargetPost? =
        posts.getPosts(setOf(postId))[postId]?.takeIf { it.isPublic }?.let { TargetPost(it.postId, it.blogId) }
}
