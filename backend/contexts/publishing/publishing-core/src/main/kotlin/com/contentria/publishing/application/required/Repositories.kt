package com.contentria.publishing.application.required

import com.contentria.publishing.domain.blog.Blog
import com.contentria.publishing.domain.category.CategoryTree
import com.contentria.publishing.domain.post.Post
import com.contentria.publishing.domain.post.PostStatus
import org.springframework.data.repository.Repository
import java.time.Instant
import java.util.UUID

// Spring Data 마커 리포지토리 모음입니다 (docs/architecture/02-context-architecture.md, 리포지토리). 여기에 선언된 메서드만 노출됩니다.

interface BlogRepository : Repository<Blog, UUID> {
    fun save(blog: Blog): Blog
    fun findById(id: UUID): Blog?
    fun findByIdIn(ids: Collection<UUID>): List<Blog>
    fun findBySlug(slug: String): Blog?
    fun existsBySlug(slug: String): Boolean
    fun countByOwnerId(ownerId: UUID): Long
    fun findByOwnerIdOrderByCreatedAtAsc(ownerId: UUID): List<Blog>
    fun findByOwnerIdInOrderByCreatedAtAsc(ownerIds: Collection<UUID>): List<Blog>
    fun count(): Long
    fun findForAdmin(pattern: String, limit: Int, offset: Int): List<Blog>
    fun countForAdmin(pattern: String): Long
}

interface CategoryTreeRepository : Repository<CategoryTree, UUID> {
    fun save(tree: CategoryTree): CategoryTree
    fun findById(id: UUID): CategoryTree?

    /** 편집용 트리를 조회하며 커밋 시 버전을 증가시킵니다. 쿼리와 잠금 설정은 엔티티의 네임드 쿼리에 정의되어 있습니다. */
    fun findForEdit(id: UUID): CategoryTree?
}

interface PostRepository : Repository<Post, UUID> {
    fun save(post: Post): Post
    fun findById(id: UUID): Post?
    fun delete(post: Post)
    fun existsByCategoryIdIn(categoryIds: Collection<UUID>): Boolean
    fun countByCategoriesInBlog(blogId: UUID): List<CategoryPostCountRow>


    /** 동명의 [Post] 네임드 쿼리입니다. [pattern]은 LIKE 패턴이며, [exceptPostId]로 대상 게시글 자신의 슬러그는 제외합니다. */
    fun findSlugsTakenInBlog(blogId: UUID, pattern: String, exceptPostId: UUID): List<String>

    /** publishing-api 제공을 위한 동명의 [Post] 네임드 쿼리입니다. */
    fun findReferences(postIds: Collection<UUID>): List<PostReferenceRow>

    /** 다른 컨텍스트가 순위를 매긴 게시글 화면에 제목을 제공하기 위한 동명의 [Post] 네임드 쿼리입니다. */
    fun findTitles(postIds: Collection<UUID>): List<PostTitleRow>

    /** 독자 화면에 공개 게시글의 제목과 주소를 제공하기 위한 동명의 [Post] 네임드 쿼리입니다. */
    fun findPublishedTitles(postIds: Collection<UUID>): List<PublishedTitleRow>
    fun countByBlogIdAndStatus(blogId: UUID, status: PostStatus): Long

    /** 현재 슬러그 또는 이전 슬러그([slug])가 블로그 내에서 가리키는 게시글을 조회합니다. */
    fun findBySlugInBlog(blogId: UUID, slug: String): Post?

    // [offset]만큼 건너뛰고 [limit]개 행을 조회하는 페이지 쿼리와 전체 개수 쿼리입니다. 동명의 [Post] 네임드 쿼리에 대응합니다.

    fun findPublishedInBlog(blogId: UUID, limit: Int, offset: Int): List<PostRow>
    fun countPublishedInBlog(blogId: UUID): Long

    /** 쿼리 파라미터 위치를 통일하기 위해 [limit]과 [offset]을 [categoryIds] 앞에 배치합니다. */
    fun findPublishedInCategories(blogId: UUID, limit: Int, offset: Int, categoryIds: Collection<UUID>): List<PostRow>
    fun countPublishedInCategories(blogId: UUID, categoryIds: Collection<UUID>): Long

    fun findRecentPublished(limit: Int, offset: Int): List<PostRow>
    fun countRecentPublished(): Long

    fun findRecentPublishedWithVideo(limit: Int, offset: Int): List<PostRow>
    fun countRecentPublishedWithVideo(): Long

    /** 소유자 전용 목록으로 모든 상태의 게시글을 최근 수정순으로 조회합니다. */
    fun findInBlogByUpdate(blogId: UUID, limit: Int, offset: Int): List<PostRow>
    fun countInBlog(blogId: UUID): Long

    fun countByStatus(status: PostStatus): Long
    fun countByStatusAndPublishedAtGreaterThanEqual(status: PostStatus, since: Instant): Long
    fun countStatsByBlogs(blogIds: Collection<UUID>): List<BlogPostCountRow>
    fun findForAdmin(pattern: String, statuses: Collection<PostStatus>, limit: Int, offset: Int): List<AdminPostRow>
    fun countForAdmin(pattern: String, statuses: Collection<PostStatus>): Long
}
