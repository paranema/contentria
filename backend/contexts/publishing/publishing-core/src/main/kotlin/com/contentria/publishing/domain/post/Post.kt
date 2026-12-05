package com.contentria.publishing.domain.post

import com.contentria.publishing.domain.PublishingSchema
import com.contentria.publishing.domain.slug.Slugs
import com.contentria.shared.id.Ids
import com.contentria.shared.persistence.AuditableEntity
import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.NamedQuery
import jakarta.persistence.OneToMany
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/**
 * 블로그의 게시글 애그리거트입니다 (docs/contexts/publishing/01-rules.md, 흐름 3~5, 글 slug).
 *
 * 작성자는 항상 블로그 소유자와 같으므로 데이터 불일치를 막기 위해 블로그 ID만 보관하고 소유자는 블로그에서 조회합니다.
 *
 * [slug]는 현재 주소이며, [PostSlug] 목록은 현재 슬러그를 포함해 게시글이 가졌던 모든 슬러그를 보관하여 이전 주소 접근 시 리다이렉트를 지원합니다.
 * 블로그 내 슬러그 중복 여부는 `post_slugs(blog_id, slug)` 고유 제약 조건과 함께 유스케이스에서 검증합니다.
 */
@Entity
@Table(name = "posts", schema = PublishingSchema.NAME)
// 대상 게시글 본인의 슬러그를 제외하고 블로그 내에서 특정 접두사로 시작하는 모든 슬러그를 조회합니다. 슬러그에는 LIKE 와일드카드가 포함되지 않습니다.
@NamedQuery(
    name = "Post.findSlugsTakenInBlog",
    query = "select s.value from PostSlug s where s.blogId = ?1 and s.value like ?2 and s.post.id <> ?3",
)
// 다른 컨텍스트(publishing-api)에서 순위가 매겨진 게시글 목록의 제목을 본문 없이 조회합니다.
@NamedQuery(
    name = "Post.findTitles",
    query = "select p.id as postId, p.blogId as blogId, p.title as title, p.slug as slug from Post p where p.id in ?1",
)
// 알림함처럼 게시글을 ID로 참조하는 독자 화면용 쿼리로, 공개 게시글만 반환하여 비공개 전환되거나 삭제된 글을 제외합니다.
@NamedQuery(
    name = "Post.findPublishedTitles",
    query = "select p.id as postId, b.slug as blogSlug, p.title as title, p.slug as slug from Post p " +
        "join Blog b on b.id = p.blogId where p.id in ?1 and " +
        "p.status = com.contentria.publishing.domain.post.PostStatus.PUBLISHED",
)
// 다른 컨텍스트(publishing-api)에 각 게시글의 소속 블로그, 소유자, 공개 여부, 직접 지정 대표 썸네일 주소를 제공합니다.
@NamedQuery(
    name = "Post.findReferences",
    query = "select p.id as postId, p.blogId as blogId, b.ownerId as ownerId, p.status as status, " +
        "p.thumbnailUrl as thumbnailUrl from Post p join Blog b on b.id = p.blogId where p.id in ?1",
)
// 블로그 내에서 현재 슬러그 또는 이전 슬러그가 가리키는 게시글을 조회합니다.
@NamedQuery(
    name = "Post.findBySlugInBlog",
    query = "select s.post from PostSlug s where s.blogId = ?1 and s.value = ?2",
)
// 오프셋과 제한 개수를 사용하는 페이지 단위 목록 쿼리와 전체 개수 쿼리입니다 (02-implementation, 목록의 페이지).
// 시각이 같을 때는 ID 순으로 정렬하여 페이지 경계를 안정적으로 유지하며, 최대 10만 자인 본문은 조회 컬럼에서 제외합니다.
@NamedQuery(
    name = "Post.findPublishedInBlog",
    query = "select p.id as postId, b.slug as blogSlug, p.categoryId as categoryId, p.title as title, " +
        "p.summary as summary, p.status as status, p.hiddenByAdmin as hiddenByAdmin, p.publishedAt as publishedAt, p.slug as slug, " +
        "p.updatedAt as updatedAt, b.ownerId as authorId from Post p join Blog b on b.id = p.blogId where p.blogId = ?1 and " +
        "p.status = com.contentria.publishing.domain.post.PostStatus.PUBLISHED order by p.publishedAt desc, p.id desc " +
        "limit ?2 offset ?3",
)
@NamedQuery(
    name = "Post.countPublishedInBlog",
    query = "select count(p) from Post p where p.blogId = ?1 and p.status = com.contentria.publishing.domain.post.PostStatus.PUBLISHED",
)
@NamedQuery(
    name = "Post.findPublishedInCategories",
    query = "select p.id as postId, b.slug as blogSlug, p.categoryId as categoryId, p.title as title, " +
        "p.summary as summary, p.status as status, p.hiddenByAdmin as hiddenByAdmin, p.publishedAt as publishedAt, p.slug as slug, " +
        "p.updatedAt as updatedAt, b.ownerId as authorId from Post p join Blog b on b.id = p.blogId where p.blogId = ?1 and " +
        "p.categoryId in ?4 and p.status = com.contentria.publishing.domain.post.PostStatus.PUBLISHED order by " +
        "p.publishedAt desc, p.id desc limit ?2 offset ?3",
)
@NamedQuery(
    name = "Post.countPublishedInCategories",
    query = "select count(p) from Post p where p.blogId = ?1 and p.categoryId in ?2 and " +
        "p.status = com.contentria.publishing.domain.post.PostStatus.PUBLISHED",
)
@NamedQuery(
    name = "Post.findRecentPublished",
    query = "select p.id as postId, b.slug as blogSlug, p.categoryId as categoryId, p.title as title, " +
        "p.summary as summary, p.status as status, p.hiddenByAdmin as hiddenByAdmin, p.publishedAt as publishedAt, p.slug as slug, " +
        "p.updatedAt as updatedAt, b.ownerId as authorId from Post p join Blog b on b.id = p.blogId where p.status = " +
        "com.contentria.publishing.domain.post.PostStatus.PUBLISHED order by p.publishedAt desc, p.id desc limit ?1 offset ?2",
)
@NamedQuery(
    name = "Post.countRecentPublished",
    query = "select count(p) from Post p where p.status = com.contentria.publishing.domain.post.PostStatus.PUBLISHED",
)
@NamedQuery(
    name = "Post.findRecentPublishedWithVideo",
    query = "select p.id as postId, b.slug as blogSlug, p.categoryId as categoryId, p.title as title, " +
        "p.summary as summary, p.status as status, p.hiddenByAdmin as hiddenByAdmin, p.publishedAt as publishedAt, p.slug as slug, " +
        "p.updatedAt as updatedAt, b.ownerId as authorId from Post p join Blog b on b.id = p.blogId where p.status = " +
        "com.contentria.publishing.domain.post.PostStatus.PUBLISHED and p.videoId is not null " +
        "order by p.publishedAt desc, p.id desc limit ?1 offset ?2",
)
@NamedQuery(
    name = "Post.countRecentPublishedWithVideo",
    query = "select count(p) from Post p where p.status = com.contentria.publishing.domain.post.PostStatus.PUBLISHED and p.videoId is not null",
)
@NamedQuery(
    name = "Post.findInBlogByUpdate",
    query = "select p.id as postId, b.slug as blogSlug, p.categoryId as categoryId, p.title as title, " +
        "p.summary as summary, p.status as status, p.hiddenByAdmin as hiddenByAdmin, p.publishedAt as publishedAt, p.slug as slug, " +
        "p.updatedAt as updatedAt, b.ownerId as authorId from Post p join Blog b on b.id = p.blogId where p.blogId = ?1 " +
        "order by p.updatedAt desc, p.id desc limit ?2 offset ?3",
)
@NamedQuery(name = "Post.countInBlog", query = "select count(p) from Post p where p.blogId = ?1")
@NamedQuery(
    name = "Post.countStatsByBlogs",
    query = "select p.blogId as blogId, " +
        "sum(case when p.status = com.contentria.publishing.domain.post.PostStatus.PUBLISHED then 1L else 0L end) as publishedCount, " +
        "sum(case when p.status = com.contentria.publishing.domain.post.PostStatus.PRIVATE then 1L else 0L end) as privateCount " +
        "from Post p where p.blogId in ?1 group by p.blogId",
)
@NamedQuery(
    name = "Post.countByCategoriesInBlog",
    query = "select p.categoryId as categoryId, count(p) as postCount " +
        "from Post p where p.blogId = ?1 and p.categoryId is not null group by p.categoryId",
)
@NamedQuery(
    name = "Post.findForAdmin",
    query = "select p.id as postId, b.id as blogId, b.slug as blogSlug, b.title as blogTitle, " +
        "b.ownerId as authorId, p.title as title, p.summary as summary, p.slug as slug, " +
        "p.status as status, p.hiddenByAdmin as hiddenByAdmin, p.videoId as videoId, p.publishedAt as publishedAt, p.updatedAt as updatedAt " +
        "from Post p join Blog b on b.id = p.blogId where p.status in ?2 and " +
        "(lower(p.title) like ?1 or lower(b.slug) like ?1 or lower(b.title) like ?1) " +
        "order by coalesce(p.publishedAt, p.updatedAt) desc, p.id desc limit ?3 offset ?4",
)
@NamedQuery(
    name = "Post.countForAdmin",
    query = "select count(p) from Post p join Blog b on b.id = p.blogId where p.status in ?2 and " +
        "(lower(p.title) like ?1 or lower(b.slug) like ?1 or lower(b.title) like ?1)",
)
class Post private constructor(
    id: UUID,
    blogId: UUID,
    categoryId: UUID?,
    content: PostContent,
    slug: String,
) : AuditableEntity() {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    @Column(name = "blog_id", nullable = false, updatable = false)
    val blogId: UUID = blogId

    /** 소속 카테고리 ID이며, null이면 분류 없음을 의미합니다. 카테고리가 삭제된 경우에도 안전하게 동작합니다 (02-implementation). */
    @Column(name = "category_id")
    var categoryId: UUID? = categoryId
        protected set

    /** 게시글에 첨부된 단일 영상 ID이며, 없으면 null입니다. 재생 가능 여부는 미디어 컨텍스트에서 판단합니다. */
    @Column(name = "video_id")
    var videoId: UUID? = null
        protected set

    /** 작성자가 직접 지정한 대표 썸네일 이미지 주소이며, 지정하지 않으면 null입니다. 실제 노출 가능 여부는 미디어 컨텍스트에서 검증합니다. */
    @Column(name = "thumbnail_url", length = THUMBNAIL_URL_MAX_LENGTH)
    var thumbnailUrl: String? = null
        protected set

    @Column(name = "title", nullable = false, length = TITLE_MAX_LENGTH)
    var title: String = validTitle(content.title)
        protected set

    @Column(name = "body", nullable = false, columnDefinition = "text")
    var body: String = validBody(content.body)
        protected set

    @Column(name = "summary", nullable = false, length = PostSummary.MAX_LENGTH)
    var summary: String = content.summary.text
        protected set

    @Column(name = "summary_written", nullable = false)
    var summaryWrittenByAuthor: Boolean = content.summary.writtenByAuthor
        protected set

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    var status: PostStatus = PostStatus.DRAFT
        protected set

    /** 관리자가 운영 정책에 따라 비공개로 전환했는지 여부입니다. true이면 작성자가 직접 공개로 되돌릴 수 없습니다. */
    @Column(name = "hidden_by_admin", nullable = false)
    var hiddenByAdmin: Boolean = false
        protected set

    /** 최초 발행 시각이며, 이후 비공개 전환 후 재발행하더라도 변경되지 않습니다. */
    @Column(name = "published_at")
    var publishedAt: Instant? = null
        protected set

    @Column(name = "slug", nullable = false, length = SLUG_MAX_LENGTH)
    var slug: String = validSlug(slug)
        protected set

    @OneToMany(mappedBy = "post", cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.LAZY)
    private val slugHistory: MutableList<PostSlug> = mutableListOf()

    /** 현재 [slug]로 리다이렉트되는 이전 슬러그 목록입니다. 공개된 적 없는 임시 저장 글에서는 항상 비어 있습니다. */
    val oldSlugs: List<String>
        get() = slugHistory.map { it.value }.filter { it != slug }

    init {
        slugHistory.add(PostSlug(this, this.slug))
    }

    /** 수정된 제목, 본문, 요약, 카테고리를 반영합니다. 새 제목에서 재생성한 [draftSlug]는 공개된 적 없는 임시 저장 글에서만 허용됩니다. */
    fun revise(content: PostContent, categoryId: UUID?, draftSlug: String? = null) {
        if (draftSlug != null && status != PostStatus.DRAFT) throw PostException.SlugFollowsTitleOnlyInDraft()
        title = validTitle(content.title)
        body = validBody(content.body)
        summary = content.summary.text
        summaryWrittenByAuthor = content.summary.writtenByAuthor
        this.categoryId = categoryId
        draftSlug?.let(::changeSlug)
    }

    /** 첨부 영상을 최대 1개 지정하며, null을 전달하면 첨부를 해제합니다 (01-rules, 첨부 영상). */
    fun chooseVideo(videoId: UUID?) {
        this.videoId = videoId
    }

    /** 대표 썸네일 이미지 주소를 지정하며, null이나 공백을 전달하면 직접 지정을 해제합니다. */
    fun chooseThumbnail(rawUrl: String?) {
        val normalized = rawUrl?.trim()?.takeIf { it.isNotEmpty() }
        if (normalized != null) {
            if (normalized.length > THUMBNAIL_URL_MAX_LENGTH ||
                (!normalized.startsWith("https://") && !normalized.startsWith("http://"))
            ) {
                throw PostException.InvalidThumbnailUrl()
            }
        }
        this.thumbnailUrl = normalized
    }

    /** 임시 저장 글을 최초로 발행합니다 (`DRAFT` -> `PUBLISHED`). 유스케이스에서 PostPublished 이벤트를 함께 기록합니다. */
    fun publish(now: Instant) {
        if (status != PostStatus.DRAFT) throw PostException.StatusTransitionNotAllowed(status, "be published")
        status = PostStatus.PUBLISHED
        publishedAt = now
    }

    /** 발행된 글을 비공개로 전환합니다 (`PUBLISHED` -> `PRIVATE`). 이미 주소가 공개된 적이 있으므로 임시 저장으로 되돌아가지 않습니다. */
    fun hide() {
        if (status != PostStatus.PUBLISHED) throw PostException.StatusTransitionNotAllowed(status, "be hidden")
        status = PostStatus.PRIVATE
        hiddenByAdmin = false
    }

    /** 관리자가 발행된 글을 비공개로 전환합니다 (`PUBLISHED` -> `PRIVATE`, 작성자 재공개 잠금). */
    fun hideByAdmin() {
        if (status != PostStatus.PUBLISHED) throw PostException.StatusTransitionNotAllowed(status, "be hidden")
        status = PostStatus.PRIVATE
        hiddenByAdmin = true
    }

    /** 비공개 글을 다시 공개합니다 (`PRIVATE` -> `PUBLISHED`). 관리자가 비공개 처리한 글은 작성자가 직접 풀 수 없습니다. */
    fun republish() {
        if (hiddenByAdmin) throw PostException.HiddenByAdmin()
        if (status != PostStatus.PRIVATE) throw PostException.StatusTransitionNotAllowed(status, "be republished")
        status = PostStatus.PUBLISHED
    }

    /** 관리자가 비공개 글을 다시 공개하고 관리자 비공개 잠금을 해제합니다. */
    fun republishByAdmin() {
        if (status != PostStatus.PRIVATE) throw PostException.StatusTransitionNotAllowed(status, "be republished")
        status = PostStatus.PUBLISHED
        hiddenByAdmin = false
    }

    /** 게시글 주소를 [newSlug]로 변경합니다. 임시 저장 글은 기존 슬러그를 교체하고, 공개 이력이 있는 글은 이전 슬러그를 리다이렉트용으로 남깁니다. */
    fun changeSlug(newSlug: String) {
        val slug = validSlug(newSlug)
        if (slug == this.slug) return

        if (status == PostStatus.DRAFT) {
            slugHistory.removeIf { it.value == this.slug }
        }
        if (slugHistory.none { it.value == slug }) slugHistory.add(PostSlug(this, slug))
        this.slug = slug
    }

    fun hasSlug(slug: String): Boolean = slugHistory.any { it.value == slug }

    override fun equals(other: Any?): Boolean =
        this === other || (other is Post && id == other.id)

    override fun hashCode(): Int = id.hashCode()

    companion object {

        const val TITLE_MAX_LENGTH = 150
        const val BODY_MAX_LENGTH = 100_000
        const val SLUG_MAX_LENGTH = 100
        const val THUMBNAIL_URL_MAX_LENGTH = 500

        /** 사용 가능한 [slug]를 받아 새 게시글을 임시 저장 상태로 생성합니다 (01-rules, 흐름 3의 5번). */
        fun draft(blogId: UUID, content: PostContent, slug: String, categoryId: UUID? = null): Post =
            Post(Ids.newId(), blogId, categoryId, content, slug)

        private fun validTitle(raw: String): String {
            val title = raw.trim()
            if (title.length !in 1..TITLE_MAX_LENGTH) throw PostException.InvalidTitle()
            return title
        }

        private fun validBody(body: String): String {
            if (body.length > BODY_MAX_LENGTH) throw PostException.InvalidBody(body.length)
            return body
        }

        private fun validSlug(slug: String): String {
            if (!Slugs.isValid(slug, SLUG_MAX_LENGTH)) throw PostException.InvalidSlug(slug)
            return slug
        }
    }
}
