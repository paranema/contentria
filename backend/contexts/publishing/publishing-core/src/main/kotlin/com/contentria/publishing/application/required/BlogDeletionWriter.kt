package com.contentria.publishing.application.required

import java.util.UUID

data class LockedBlogTarget(
    val blogId: UUID,
    val ownerId: UUID,
)

/** 블로그와 하위 카테고리 트리·게시글·슬러그 이력을 외래키 순서에 맞춰 일괄 물리 삭제하는 포트입니다. */
interface BlogDeletionWriter {

    /** 동시 삭제·수정을 직렬화하기 위해 슬러그로 블로그 행을 잠그고 식별자와 소유자를 조회합니다. */
    fun lockBySlug(slug: String): LockedBlogTarget?

    /** 지정한 블로그와 하위 데이터를 외래키 역순으로 물리 삭제하고, 삭제된 게시글 ID 목록을 반환합니다. */
    fun deleteBlogAndChildren(blogId: UUID): List<UUID>
}
