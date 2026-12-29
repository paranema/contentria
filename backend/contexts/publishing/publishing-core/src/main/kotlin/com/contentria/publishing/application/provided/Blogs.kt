package com.contentria.publishing.application.provided

import java.util.UUID

/** 블로그 생성 유스케이스입니다. */
interface CreateBlogUseCase {
    /** 샘플 카테고리와 샘플 임시 저장 글을 포함하여 블로그를 생성합니다. */
    fun create(command: CreateBlogCommand): BlogView
}

data class CreateBlogCommand(
    val ownerId: UUID,
    val slug: String,
    val title: String,
    val description: String?,
    val allowReservedSlug: Boolean = false,
)

interface ChangeBlogSettingsUseCase {
    fun change(command: ChangeBlogSettingsCommand): BlogView
}

data class ChangeBlogSettingsCommand(val requesterId: UUID, val blogSlug: String, val title: String, val description: String?)

interface GetBlogQuery {
    fun getBySlug(slug: String): BlogView?

    /** 소유자의 블로그 목록을 생성순으로 조회합니다. */
    fun getOwnedBy(ownerId: UUID): List<BlogView>
}

data class BlogView(val blogId: UUID, val ownerId: UUID, val slug: String, val title: String, val description: String?)
