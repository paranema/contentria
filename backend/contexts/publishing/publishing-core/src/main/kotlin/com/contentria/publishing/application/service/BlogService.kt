package com.contentria.publishing.application.service

import com.contentria.publishing.application.provided.BlogView
import com.contentria.publishing.application.provided.ChangeBlogSettingsCommand
import com.contentria.publishing.application.provided.ChangeBlogSettingsUseCase
import com.contentria.publishing.application.provided.CreateBlogCommand
import com.contentria.publishing.application.provided.CreateBlogUseCase
import com.contentria.publishing.application.provided.GetBlogQuery
import com.contentria.publishing.application.provided.PublishingUseCaseException
import com.contentria.publishing.application.required.BlogRepository
import com.contentria.publishing.application.required.BloggerStatusPort
import com.contentria.publishing.application.required.CategoryTreeRepository
import com.contentria.publishing.application.required.PostRepository
import com.contentria.publishing.domain.blog.Blog
import com.contentria.publishing.domain.category.CategoryTree
import com.contentria.publishing.domain.post.Post
import com.contentria.publishing.domain.post.PostContent
import com.contentria.publishing.domain.slug.Slugs
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import java.util.UUID

/** 블로그 개설, 조회, 설정 변경을 처리하는 서비스입니다. */
@Service
class BlogService(
    private val blogs: BlogRepository,
    private val trees: CategoryTreeRepository,
    private val posts: PostRepository,
    private val bloggers: BloggerStatusPort,
    private val summaries: PostSummaries,
    private val transactions: TransactionTemplate,
) : CreateBlogUseCase, ChangeBlogSettingsUseCase, GetBlogQuery {

    /**
     * 새로 생성되는 애그리거트는 경합 대상이 없으므로 블로그, 카테고리 트리, 샘플 글을 단일 트랜잭션에서 생성합니다
     * (02-implementation, 한 트랜잭션에 여러 애그리거트를 만드는 경우).
     */
    override fun create(command: CreateBlogCommand): BlogView {
        // 흐름 1의 1번: 향후 원격 호출 분리를 고려하여 트랜잭션 시작 전에 계정 활성 상태를 확인합니다.
        if (!bloggers.canPublish(command.ownerId)) throw PublishingUseCaseException.BloggerNotActive()

        return try {
            transactions.execute { createInTransaction(command) }!!
        } catch (e: DataIntegrityViolationException) {
            // 흐름 1의 5번: 아래 사전 검사를 동시에 통과한 두 요청이 같은 주소로 경합한 경우 처리합니다.
            throw PublishingUseCaseException.BlogSlugTaken()
        }
    }

    private fun createInTransaction(command: CreateBlogCommand): BlogView {
        // 흐름 1의 2번: 소유자의 최대 블로그 개설 한도를 확인합니다.
        if (blogs.countByOwnerId(command.ownerId) >= Blog.MAX_PER_OWNER) throw PublishingUseCaseException.BlogLimitReached()
        // 흐름 1의 3, 4번: 블로그 입력값 및 예약어 여부를 검증하며 생성합니다.
        val blog = Blog.create(
            command.ownerId,
            command.slug,
            command.title,
            command.description,
            command.allowReservedSlug,
        )
        // 흐름 1의 5번: 슬러그 중복 여부를 확인합니다.
        if (blogs.existsBySlug(blog.slug)) throw PublishingUseCaseException.BlogSlugTaken()

        val saved = blogs.save(blog)
        val tree = trees.save(CategoryTree.createFor(saved.id).apply { replaceWith(BlogSamples.categories) })
        BlogSamples.posts.forEach { sample ->
            val content = PostContent(sample.title, sample.body, summaries.of(sample.body, written = null))
            val slug = Slugs.from(sample.title, fallback = "post", maxLength = Post.SLUG_MAX_LENGTH)
            val categoryId = tree.categories.single { it.name == sample.categoryName }.id
            posts.save(Post.draft(saved.id, content, slug, categoryId))
        }
        return saved.view()
    }

    override fun change(command: ChangeBlogSettingsCommand): BlogView {
        if (!bloggers.canPublish(command.requesterId)) throw PublishingUseCaseException.BloggerNotActive()

        return transactions.execute {
            val blog = blogs.findBySlug(command.blogSlug) ?: throw PublishingUseCaseException.BlogNotFound()
            if (!blog.isOwnedBy(command.requesterId)) throw PublishingUseCaseException.NotBlogOwner()
            blog.changeSettings(command.title, command.description)
            blog.view()
        }!!
    }

    @Transactional(readOnly = true)
    override fun getBySlug(slug: String): BlogView? = blogs.findBySlug(slug)?.view()

    @Transactional(readOnly = true)
    override fun getOwnedBy(ownerId: UUID): List<BlogView> = blogs.findByOwnerIdOrderByCreatedAtAsc(ownerId).map { it.view() }

    private fun Blog.view() = BlogView(id, ownerId, slug, title, description)
}
