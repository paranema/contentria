package com.contentria.publishing.application.service

import com.contentria.publishing.api.event.PostDeleted
import com.contentria.publishing.api.event.PostPublished
import com.contentria.publishing.application.provided.ChangePostSlugUseCase
import com.contentria.publishing.application.provided.ChangePostStatusUseCase
import com.contentria.publishing.application.provided.DeletePostUseCase
import com.contentria.publishing.application.provided.GetMyPostsQuery
import com.contentria.publishing.application.provided.PostPage
import com.contentria.publishing.application.provided.PostView
import com.contentria.publishing.application.provided.PublishingUseCaseException
import com.contentria.publishing.application.provided.RevisePostCommand
import com.contentria.publishing.application.provided.RevisePostUseCase
import com.contentria.publishing.application.provided.WritePostCommand
import com.contentria.publishing.application.provided.WritePostUseCase
import com.contentria.publishing.application.required.BlogRepository
import com.contentria.publishing.application.required.BloggerStatusPort
import com.contentria.publishing.application.required.CategoryTreeRepository
import com.contentria.publishing.application.required.PostEvents
import com.contentria.publishing.application.required.PostRepository
import com.contentria.publishing.domain.blog.Blog
import com.contentria.publishing.domain.post.Post
import com.contentria.publishing.domain.post.PostContent
import com.contentria.publishing.domain.post.PostStatus
import com.contentria.publishing.domain.slug.Slugs
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.util.UUID

/** 블로그 소유자의 게시글 작성, 수정, 상태 변경, 삭제 및 조회를 처리하는 서비스입니다 (docs/contexts/publishing/01-rules.md, 흐름 3~5, 글 slug). */
@Service
class PostService(
    private val blogs: BlogRepository,
    private val trees: CategoryTreeRepository,
    private val posts: PostRepository,
    private val bloggers: BloggerStatusPort,
    private val events: PostEvents,
    private val summaries: PostSummaries,
    private val imageLinks: PostImageLinks,
    private val transactions: TransactionTemplate,
    private val clock: Clock,
) : WritePostUseCase, RevisePostUseCase, ChangePostSlugUseCase, ChangePostStatusUseCase, DeletePostUseCase, GetMyPostsQuery {

    override fun write(command: WritePostCommand): PostView {
        imageLinks.requireWithinLimit(command.body)
        return writeDraft(command).also {
            imageLinks.afterSave(it.postId, command.requesterId, command.body, command.videoId, it.thumbnailUrl)
        }
    }

    private fun writeDraft(command: WritePostCommand): PostView = asBlogger(command.requesterId) {
        // 흐름 3의 2번: 블로그 존재 여부와 소유자 권한을 확인합니다.
        val blog = blogs.findBySlug(command.blogSlug) ?: throw PublishingUseCaseException.BlogNotFound()
        if (!blog.isOwnedBy(command.requesterId)) throw PublishingUseCaseException.NotBlogOwner()
        // 흐름 3의 3번: 지정한 카테고리가 해당 블로그 소속인지 확인합니다.
        requireCategoryOf(blog, command.categoryId)
        // 흐름 3의 4번: 본문과 요약을 구성하고 제목에서 사용 가능한 슬러그를 생성합니다.
        val content = PostContent(command.title, command.body, summaries.of(command.body, command.summary))
        val draft = Post.draft(blog.id, content, slug = placeholderSlug(), categoryId = command.categoryId)
        draft.changeSlug(freeSlugFromTitle(draft))
        draft.chooseVideo(command.videoId)
        draft.chooseThumbnail(command.thumbnailUrl)
        posts.save(draft).view()
    }

    override fun revise(command: RevisePostCommand): PostView {
        imageLinks.requireWithinLimit(command.body)
        return reviseContent(command).also {
            imageLinks.afterSave(it.postId, command.requesterId, command.body, command.videoId, it.thumbnailUrl)
        }
    }

    private fun reviseContent(command: RevisePostCommand): PostView = asBlogger(command.requesterId) {
        val (post, blog) = ownedPost(command.requesterId, command.postId)
        requireCategoryOf(blog, command.categoryId)

        val content = PostContent(command.title, command.body, summaries.of(command.body, command.summary))
        val titleChanged = content.title.trim() != post.title
        post.revise(content, command.categoryId)
        post.chooseVideo(command.videoId)
        post.chooseThumbnail(command.thumbnailUrl)
        // 임시 저장 글은 해당 슬러그로 공개된 적이 없으므로 제목이 바뀌면 슬러그도 함께 변경합니다 (글 slug, 발행 전).
        if (post.status == PostStatus.DRAFT && titleChanged) post.changeSlug(freeSlugFromTitle(post))
        post.view()
    }

    override fun changeSlug(requesterId: UUID, postId: UUID, newSlug: String?): PostView = asBlogger(requesterId) {
        val (post, _) = ownedPost(requesterId, postId)
        val slug = if (newSlug.isNullOrBlank()) {
            freeSlugFromTitle(post)
        } else {
            newSlug.trim().also { typed ->
                if (posts.findSlugsTakenInBlog(post.blogId, typed, post.id).contains(typed)) {
                    throw PublishingUseCaseException.PostSlugTaken()
                }
            }
        }
        post.changeSlug(slug)
        post.view()
    }

    /** 항상 최초 발행에 해당하므로 동일 트랜잭션 내에서 PostPublished 이벤트를 함께 기록합니다 (02-implementation, 이벤트). */
    override fun publish(requesterId: UUID, postId: UUID): PostView = asBlogger(requesterId) {
        val (post, blog) = ownedPost(requesterId, postId)
        post.publish(clock.instant())
        events.published(PostPublished(post.id, blog.id, blog.ownerId, post.publishedAt!!))
        post.view()
    }

    override fun hide(requesterId: UUID, postId: UUID): PostView = changeStatus(requesterId, postId, Post::hide)

    override fun republish(requesterId: UUID, postId: UUID): PostView = changeStatus(requesterId, postId, Post::republish)

    /** 게시글과 연결된 현재 및 이전 슬러그를 함께 삭제하고 PostDeleted 이벤트를 기록합니다 (흐름 5). */
    override fun delete(requesterId: UUID, postId: UUID) {
        asBlogger(requesterId) {
            val (post, blog) = ownedPost(requesterId, postId)
            posts.delete(post)
            events.deleted(PostDeleted(post.id, blog.id))
        }
        imageLinks.afterDelete(postId)
    }

    override fun get(requesterId: UUID, postId: UUID): PostView =
        transactions.execute { ownedPost(requesterId, postId).first.view() }!!

    override fun list(requesterId: UUID, blogSlug: String, page: Int): PostPage = transactions.execute {
        val offset = PostPages.offsetOf(page)
        val blog = blogs.findBySlug(blogSlug) ?: throw PublishingUseCaseException.BlogNotFound()
        if (!blog.isOwnedBy(requesterId)) throw PublishingUseCaseException.NotBlogOwner()
        PostPages.of(posts.findInBlogByUpdate(blog.id, PostPage.SIZE, offset), page, posts.countInBlog(blog.id))
    }!!

    private fun changeStatus(requesterId: UUID, postId: UUID, change: (Post) -> Unit): PostView = asBlogger(requesterId) {
        val (post, _) = ownedPost(requesterId, postId)
        change(post)
        post.view()
    }

    /**
     * 활성 블로거 권한을 확인한 뒤 [block]을 트랜잭션 안에서 실행합니다.
     * 원격 호출 분리를 고려하여 트랜잭션 시작 전에 계정을 확인하며, 동시 요청으로 슬러그 고유 제약 조건이 위반되면 재시도 가능하도록 예외로 변환합니다 (02-implementation, DB 제약).
     */
    private fun <T> asBlogger(requesterId: UUID, block: () -> T): T {
        if (!bloggers.canPublish(requesterId)) throw PublishingUseCaseException.BloggerNotActive()
        return try {
            transactions.execute { block() }!!
        } catch (e: DataIntegrityViolationException) {
            throw PublishingUseCaseException.PostSlugTaken()
        }
    }

    /** 블로그 소유자 본인인 경우에만 게시글과 블로그를 반환하며, 그 외에는 게시글 상태와 무관하게 존재하지 않는 글로 응답합니다. */
    private fun ownedPost(requesterId: UUID, postId: UUID): Pair<Post, Blog> {
        val post = posts.findById(postId) ?: throw PublishingUseCaseException.PostNotFound()
        val blog = blogs.findById(post.blogId) ?: throw PublishingUseCaseException.PostNotFound()
        if (!blog.isOwnedBy(requesterId)) throw PublishingUseCaseException.PostNotFound()
        return post to blog
    }

    private fun requireCategoryOf(blog: Blog, categoryId: UUID?) {
        if (categoryId == null) return
        val tree = trees.findById(blog.id)
        if (tree == null || !tree.contains(categoryId)) throw PublishingUseCaseException.CategoryNotInBlog()
    }

    /** 블로그의 다른 게시글이 현재 사용 중이거나 과거에 사용했던 모든 슬러그와 겹치지 않도록 제목 기반 슬러그에 접미사를 붙입니다. */
    private fun freeSlugFromTitle(post: Post): String {
        val base = Slugs.from(post.title, fallback = "post", maxLength = Post.SLUG_MAX_LENGTH)
        val taken = posts.findSlugsTakenInBlog(post.blogId, "$base%", post.id).toSet()
        return Slugs.nextAvailable(base, taken, Post.SLUG_MAX_LENGTH)
    }

    /** 새 게시글 객체 생성 시 임시로 부여하는 슬러그이며, 실제 저장 전에 제목 기반 슬러그로 교체됩니다. */
    private fun placeholderSlug(): String = "draft-${UUID.randomUUID()}"

    private fun Post.view() = PostView(
        postId = id, blogId = blogId, categoryId = categoryId, title = title, body = body, summary = summary,
        summaryWrittenByAuthor = summaryWrittenByAuthor, status = status, hiddenByAdmin = hiddenByAdmin, publishedAt = publishedAt,
        slug = slug, oldSlugs = oldSlugs, videoId = videoId, thumbnailUrl = thumbnailUrl,
    )
}
