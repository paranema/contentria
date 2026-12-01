package com.contentria.publishing.application.provided

import com.contentria.publishing.domain.post.PostStatus
import java.time.Instant
import java.util.UUID

// 블로그 소유자 전용 게시글 유스케이스 모음입니다 (docs/contexts/publishing/01-rules.md, 흐름 3~5, 글 slug). 소유자가 아닌 요청은 모두 거부합니다.

interface WritePostUseCase {
    /** 새 임시 저장 글을 작성하며, 슬러그를 제목에서 생성합니다. */
    fun write(command: WritePostCommand): PostView
}

/** [summary]는 작성자가 직접 입력한 요약문이며, null이거나 공백이면 본문에서 추출합니다. */
data class WritePostCommand(
    val requesterId: UUID,
    val blogSlug: String,
    val title: String,
    val body: String,
    val summary: String?,
    val categoryId: UUID?,
    val videoId: UUID? = null,
    val thumbnailUrl: String? = null,
)

interface RevisePostUseCase {
    /** 임시 저장 글은 제목이 바뀌면 슬러그도 함께 바뀌지만, 한 번이라도 공개된 글은 기존 슬러그를 유지합니다. */
    fun revise(command: RevisePostCommand): PostView
}

data class RevisePostCommand(
    val requesterId: UUID,
    val postId: UUID,
    val title: String,
    val body: String,
    val summary: String?,
    val categoryId: UUID?,
    val videoId: UUID? = null,
    val thumbnailUrl: String? = null,
)

interface ChangePostSlugUseCase {
    /** 입력한 [newSlug]로 슬러그를 변경하며, null이면 제목에서 슬러그를 다시 생성합니다. */
    fun changeSlug(requesterId: UUID, postId: UUID, newSlug: String?): PostView
}

interface ChangePostStatusUseCase {
    fun publish(requesterId: UUID, postId: UUID): PostView
    fun hide(requesterId: UUID, postId: UUID): PostView
    fun republish(requesterId: UUID, postId: UUID): PostView
}

interface DeletePostUseCase {
    fun delete(requesterId: UUID, postId: UUID)
}

/** 임시 저장 글을 포함한 소유자 본인의 게시글 조회 포트입니다. 일반 독자 조회는 [GetPublishedPostsQuery]를 사용합니다. */
interface GetMyPostsQuery {
    fun get(requesterId: UUID, postId: UUID): PostView

    /** 모든 상태의 게시글을 최근 수정순으로 [PostPage.SIZE]개씩 조회합니다. */
    fun list(requesterId: UUID, blogSlug: String, page: Int): PostPage
}

data class PostView(
    val postId: UUID,
    val blogId: UUID,
    val categoryId: UUID?,
    val title: String,
    val body: String,
    val summary: String,
    val summaryWrittenByAuthor: Boolean,
    val status: PostStatus,
    val hiddenByAdmin: Boolean,
    val publishedAt: Instant?,
    val slug: String,
    val oldSlugs: List<String>,
    val videoId: UUID?,
    val thumbnailUrl: String? = null,
)

data class PostListItem(
    val postId: UUID,
    val blogSlug: String,
    val categoryId: UUID?,
    val title: String,
    val summary: String,
    val status: PostStatus,
    val hiddenByAdmin: Boolean,
    val publishedAt: Instant?,
    val slug: String,
    val updatedAt: Instant,
    /** 블로그 소유자 ID입니다. 프로필 정보는 출판 컨텍스트가 보관하지 않으므로 화면에서 회원 컨텍스트에 조회합니다. */
    val authorId: UUID,
)
