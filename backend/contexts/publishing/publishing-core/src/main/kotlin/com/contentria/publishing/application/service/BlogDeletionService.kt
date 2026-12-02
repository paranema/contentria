package com.contentria.publishing.application.service

import com.contentria.publishing.api.BlogDeletionException
import com.contentria.publishing.api.DeleteOwnBlogUseCase
import com.contentria.publishing.api.event.BlogDeleted
import com.contentria.publishing.application.required.BlogDeletionWriter
import com.contentria.publishing.application.required.BlogEvents
import com.contentria.publishing.application.required.BloggerStatusPort
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.util.UUID

/**
 * 소유자 본인의 블로그와 하위 게시글·카테고리를 단일 트랜잭션으로 물리 삭제하고,
 * 커밋 직후 미디어 첨부(이미지·영상)를 해제합니다.
 */
@Service
class BlogDeletionService(
    private val bloggers: BloggerStatusPort,
    private val deletionWriter: BlogDeletionWriter,
    private val blogEvents: BlogEvents,
    private val imageLinks: PostImageLinks,
    private val transactions: TransactionTemplate,
    private val clock: Clock,
) : DeleteOwnBlogUseCase {

    override fun deleteOwnBlog(requesterId: UUID, blogSlug: String) {
        if (!bloggers.canPublish(requesterId)) throw BlogDeletionException.BloggerNotActive()

        val deletedPostIds = transactions.execute {
            val target = deletionWriter.lockBySlug(blogSlug)
                ?: throw BlogDeletionException.BlogNotFound()
            if (target.ownerId != requesterId) {
                throw BlogDeletionException.NotBlogOwner()
            }
            val postIds = deletionWriter.deleteBlogAndChildren(target.blogId)
            blogEvents.deleted(
                BlogDeleted(
                    blogId = target.blogId,
                    ownerId = target.ownerId,
                    postIds = postIds,
                    deletedAt = clock.instant(),
                ),
            )
            postIds
        }!!

        deletedPostIds.forEach(imageLinks::afterDelete)
    }
}
