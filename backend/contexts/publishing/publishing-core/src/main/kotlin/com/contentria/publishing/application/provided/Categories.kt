package com.contentria.publishing.application.provided

import com.contentria.publishing.domain.category.CategoryTreeEdit
import java.util.UUID

/** 카테고리 트리 조회 유스케이스입니다 (docs/contexts/publishing/01-rules.md, 흐름 2). */
interface GetCategoryTreeQuery {
    fun get(blogSlug: String): CategoryTreeView?
}

interface EditCategoryTreeUseCase {
    /** 카테고리 트리 전체를 교체합니다. [EditCategoryTreeCommand.expectedVersion]은 편집기가 처음 불러온 트리 버전입니다. */
    fun edit(command: EditCategoryTreeCommand): CategoryTreeView
}

data class EditCategoryTreeCommand(
    val requesterId: UUID,
    val blogSlug: String,
    val expectedVersion: Long,
    val nodes: List<CategoryTreeEdit.Node>,
)

/** 표시 순서에 따라 각 상위 카테고리와 그 하위 카테고리를 이어서 나열한 트리 뷰입니다. */
data class CategoryTreeView(val blogId: UUID, val version: Long, val categories: List<CategoryView>)

data class CategoryView(
    val id: UUID,
    val name: String,
    val slug: String,
    val parentId: UUID?,
    val displayOrder: Int,
    val postCount: Long = 0,
)
