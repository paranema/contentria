package com.contentria.publishing.application.service

import com.contentria.publishing.application.provided.CategoryTreeView
import com.contentria.publishing.application.provided.CategoryView
import com.contentria.publishing.application.provided.EditCategoryTreeCommand
import com.contentria.publishing.application.provided.EditCategoryTreeUseCase
import com.contentria.publishing.application.provided.GetCategoryTreeQuery
import com.contentria.publishing.application.provided.PublishingUseCaseException
import com.contentria.publishing.application.required.BlogRepository
import com.contentria.publishing.application.required.BloggerStatusPort
import com.contentria.publishing.application.required.CategoryTreeRepository
import com.contentria.publishing.application.required.PostRepository
import com.contentria.publishing.domain.category.CategoryTree
import com.contentria.publishing.domain.category.CategoryTreeEdit
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import java.util.UUID

/** 카테고리 트리 조회 및 편집을 처리하는 서비스입니다 (docs/contexts/publishing/01-rules.md, 흐름 2). */
@Service
class CategoryTreeService(
    private val blogs: BlogRepository,
    private val trees: CategoryTreeRepository,
    private val posts: PostRepository,
    private val bloggers: BloggerStatusPort,
    private val transactions: TransactionTemplate,
) : GetCategoryTreeQuery, EditCategoryTreeUseCase {

    @Transactional(readOnly = true)
    override fun get(blogSlug: String): CategoryTreeView? =
        blogs.findBySlug(blogSlug)?.let { trees.findById(it.id) }?.view()

    override fun edit(command: EditCategoryTreeCommand): CategoryTreeView {
        if (!bloggers.canPublish(command.requesterId)) throw PublishingUseCaseException.BloggerNotActive()

        val blogId = try {
            transactions.execute { editInTransaction(command) }!!
        } catch (e: OptimisticLockingFailureException) {
            // 조회와 저장 사이에 다른 요청의 변경 사항이 먼저 커밋된 경우 발생합니다.
            throw PublishingUseCaseException.StaleCategoryTree()
        }
        // 버전 증가는 편집 트랜잭션 커밋 시점에 반영되므로 커밋 이후에 다시 조회하여 반환합니다.
        return transactions.execute { trees.findById(blogId)!!.view() }!!
    }

    /** 편집을 수행하고 대상 블로그 ID를 반환합니다. */
    private fun editInTransaction(command: EditCategoryTreeCommand): UUID {
        // 흐름 2의 1번: 블로그 존재 여부와 소유자 권한을 확인합니다.
        val blog = blogs.findBySlug(command.blogSlug) ?: throw PublishingUseCaseException.BlogNotFound()
        if (!blog.isOwnedBy(command.requesterId)) throw PublishingUseCaseException.NotBlogOwner()

        val tree = trees.findForEdit(blog.id) ?: error("Blog ${blog.id} has no category tree")
        // 편집기가 이전 버전의 트리를 기준으로 작업했으므로 다른 변경을 덮어쓰지 않도록 거부합니다.
        if (tree.version != command.expectedVersion) throw PublishingUseCaseException.StaleCategoryTree()

        val edit = CategoryTreeEdit(command.nodes)
        // 위반한 첫 번째 규칙을 순서대로 알리기 위해 5번보다 앞서 흐름 2의 2~4번을 먼저 검증합니다.
        tree.validate(edit)
        val removed = tree.categoryIdsRemovedBy(edit)
        if (removed.isNotEmpty() && posts.existsByCategoryIdIn(removed)) throw PublishingUseCaseException.CategoriesInUse()

        tree.replaceWith(edit)
        trees.save(tree)
        return blog.id
    }

    private fun CategoryTree.view(): CategoryTreeView {
        val postCounts = posts.countByCategoriesInBlog(blogId).associate { it.categoryId to it.postCount }
        return CategoryTreeView(
            blogId = blogId,
            version = checkNotNull(version) { "A stored tree has a version" },
            categories = categories.map {
                CategoryView(it.id, it.name, it.slug, it.parentId, it.displayOrder, postCounts[it.id] ?: 0L)
            },
        )
    }
}
