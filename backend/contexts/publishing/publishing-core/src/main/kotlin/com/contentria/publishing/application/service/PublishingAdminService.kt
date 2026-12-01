package com.contentria.publishing.application.service

import com.contentria.publishing.api.AdminBlogItem
import com.contentria.publishing.api.AdminBlogPage
import com.contentria.publishing.api.AdminBlogSummary
import com.contentria.publishing.api.AdminPostFilter
import com.contentria.publishing.api.AdminPostItem
import com.contentria.publishing.api.AdminPostPage
import com.contentria.publishing.api.GetAdminPublishingQuery
import com.contentria.publishing.api.ModeratePostUseCase
import com.contentria.publishing.api.PublishingAdminException
import com.contentria.publishing.api.PublishingPlatformSummary
import com.contentria.publishing.application.required.AdminPostRow
import com.contentria.publishing.application.required.BlogRepository
import com.contentria.publishing.application.required.PostRepository
import com.contentria.publishing.domain.blog.Blog
import com.contentria.publishing.domain.post.Post
import com.contentria.publishing.domain.post.PostStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.Locale
import java.util.UUID

/**
 * 관리자 콘솔의 블로그·게시글 현황 조회 및 게시글 공개 상태 제어를 담당하는 서비스입니다.
 */
@Service
class PublishingAdminService(
    private val blogs: BlogRepository,
    private val posts: PostRepository,
) : GetAdminPublishingQuery, ModeratePostUseCase {

    @Transactional(readOnly = true)
    override fun summary(publishedSince: Instant): PublishingPlatformSummary = PublishingPlatformSummary(
        totalBlogs = blogs.count(),
        publishedPosts = posts.countByStatus(PostStatus.PUBLISHED),
        privatePosts = posts.countByStatus(PostStatus.PRIVATE),
        postsPublishedToday = posts.countByStatusAndPublishedAtGreaterThanEqual(PostStatus.PUBLISHED, publishedSince),
    )

    @Transactional(readOnly = true)
    override fun blogsOfOwners(ownerIds: Set<UUID>): Map<UUID, List<AdminBlogSummary>> {
        if (ownerIds.isEmpty()) return emptyMap()
        return blogs.findByOwnerIdInOrderByCreatedAtAsc(ownerIds)
            .groupBy(
                keySelector = { it.ownerId },
                valueTransform = { AdminBlogSummary(it.id, it.slug, it.title) },
            )
    }

    @Transactional(readOnly = true)
    override fun listBlogs(query: String?, page: Int, size: Int): AdminBlogPage {
        if (page < 0) throw PublishingAdminException.InvalidFilterOrPage("페이지 번호는 0 이상이어야 합니다.")
        val safeSize = size.coerceIn(1, MAX_PAGE_SIZE)
        val offset = Math.multiplyExact(page, safeSize)
        val pattern = likePattern(query)

        val rows = blogs.findForAdmin(pattern, safeSize, offset)
        val totalItems = blogs.countForAdmin(pattern)
        val countsByBlog = if (rows.isEmpty()) {
            emptyMap()
        } else {
            posts.countStatsByBlogs(rows.map { it.id }).associateBy { it.blogId }
        }

        val items = rows.map { blog ->
            val counts = countsByBlog[blog.id]
            AdminBlogItem(
                blogId = blog.id,
                ownerId = blog.ownerId,
                slug = blog.slug,
                title = blog.title,
                description = blog.description,
                publishedPostCount = counts?.publishedCount ?: 0L,
                privatePostCount = counts?.privateCount ?: 0L,
                createdAt = blog.createdAt,
            )
        }

        val totalPages = if (totalItems == 0L) 0 else ((totalItems + safeSize - 1) / safeSize).toInt()
        return AdminBlogPage(items = items, page = page, totalItems = totalItems, totalPages = totalPages)
    }

    @Transactional(readOnly = true)
    override fun listPosts(filter: AdminPostFilter, page: Int, size: Int): AdminPostPage {
        if (page < 0) throw PublishingAdminException.InvalidFilterOrPage("페이지 번호는 0 이상이어야 합니다.")
        val safeSize = size.coerceIn(1, MAX_PAGE_SIZE)
        val offset = Math.multiplyExact(page, safeSize)
        val pattern = likePattern(filter.query)
        val statuses = parseModeratableStatuses(filter.status)

        val rows = posts.findForAdmin(pattern, statuses, safeSize, offset)
        val totalItems = posts.countForAdmin(pattern, statuses)
        val totalPages = if (totalItems == 0L) 0 else ((totalItems + safeSize - 1) / safeSize).toInt()

        return AdminPostPage(
            items = rows.map { it.toItem() },
            page = page,
            totalItems = totalItems,
            totalPages = totalPages,
        )
    }

    @Transactional
    override fun hidePost(postId: UUID): AdminPostItem {
        val (post, blog) = loadModeratablePost(postId)
        if (post.status == PostStatus.PUBLISHED) {
            post.hideByAdmin()
        } else if (!post.hiddenByAdmin) {
            // 이미 비공개 상태인 글에도 운영자 비공개 잠금을 설정할 수 있도록 허용합니다.
            post.republishByAdmin()
            post.hideByAdmin()
        }
        return post.toItem(blog)
    }

    @Transactional
    override fun republishPost(postId: UUID): AdminPostItem {
        val (post, blog) = loadModeratablePost(postId)
        if (post.status == PostStatus.PRIVATE) {
            post.republishByAdmin()
        }
        return post.toItem(blog)
    }

    private fun loadModeratablePost(postId: UUID): Pair<Post, Blog> {
        val post = posts.findById(postId) ?: throw PublishingAdminException.PostNotFound()
        val blog = blogs.findById(post.blogId) ?: throw PublishingAdminException.PostNotFound()
        if (post.status == PostStatus.DRAFT) {
            throw PublishingAdminException.InvalidPostState("미발행 개인 임시 글은 운영 전환 대상이 아닙니다.")
        }
        return post to blog
    }

    private fun parseModeratableStatuses(rawStatus: String?): List<PostStatus> {
        val trimmed = rawStatus?.trim()?.takeIf { it.isNotEmpty() }
            ?: return listOf(PostStatus.PUBLISHED, PostStatus.PRIVATE)
        return when (trimmed.uppercase(Locale.ROOT)) {
            "PUBLISHED" -> listOf(PostStatus.PUBLISHED)
            "PRIVATE" -> listOf(PostStatus.PRIVATE)
            else -> throw PublishingAdminException.InvalidFilterOrPage("지원하지 않는 게시글 상태 필터입니다: $trimmed")
        }
    }

    private fun likePattern(rawQuery: String?): String {
        val q = rawQuery?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() } ?: return "%"
        val escaped = q.replace("%", "\\%").replace("_", "\\_")
        return "%$escaped%"
    }

    private fun AdminPostRow.toItem() = AdminPostItem(
        postId = postId,
        blogId = blogId,
        blogSlug = blogSlug,
        blogTitle = blogTitle,
        authorId = authorId,
        title = title,
        summary = summary,
        slug = slug,
        status = status.name,
        hiddenByAdmin = hiddenByAdmin,
        hasVideo = videoId != null,
        publishedAt = publishedAt,
        updatedAt = updatedAt,
    )

    private fun Post.toItem(blog: Blog) = AdminPostItem(
        postId = id,
        blogId = blog.id,
        blogSlug = blog.slug,
        blogTitle = blog.title,
        authorId = blog.ownerId,
        title = title,
        summary = summary,
        slug = slug,
        status = status.name,
        hiddenByAdmin = hiddenByAdmin,
        hasVideo = videoId != null,
        publishedAt = publishedAt,
        updatedAt = updatedAt,
    )

    private companion object {
        const val MAX_PAGE_SIZE = 50
    }
}
