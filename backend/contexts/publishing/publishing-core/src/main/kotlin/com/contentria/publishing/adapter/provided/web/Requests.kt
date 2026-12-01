package com.contentria.publishing.adapter.provided.web

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size

// 요청 DTO의 크기 제한은 비정상적인 입력만 조기에 차단하며, 실제 도메인 규칙은 도메인 계층에서 검증합니다 (01-rules, 처음 정하는 값).

data class CreateBlogRequest(
    @field:NotBlank @field:Size(max = 100) val slug: String,
    @field:NotBlank @field:Size(max = 200) val title: String,
    @field:Size(max = 1000) val description: String? = null,
)

data class ChangeBlogSettingsRequest(
    @field:NotBlank @field:Size(max = 200) val title: String,
    @field:Size(max = 1000) val description: String? = null,
)

data class EditCategoryTreeRequest(
    @field:NotNull val version: Long,
    @field:Size(max = 200) @field:Valid val categories: List<CategoryNodeRequest>,
)

/** [key]는 기존 카테고리 ID이거나 새 카테고리를 가리키는 임시 키이며, [parentKey]는 상위 노드의 키를 가리킵니다. */
data class CategoryNodeRequest(
    @field:NotBlank @field:Size(max = 100) val key: String,
    @field:Size(max = 200) val name: String,
    @field:Size(max = 100) val parentKey: String? = null,
)

/** 비정상적인 크기의 입력만 조기에 차단하며, 게시글의 세부 길이 제한은 도메인에서 검증합니다 (01-rules, 처음 정하는 값). */
data class PostRequest(
    @field:NotNull @field:Size(max = 1000) val title: String,
    @field:NotNull @field:Size(max = 200_000) val body: String,
    @field:Size(max = 2000) val summary: String? = null,
    val categoryId: java.util.UUID? = null,
    /** 첨부할 영상 ID이며, 첨부 영상이 없으면 null입니다 (01-rules, 첨부 영상). */
    val videoId: java.util.UUID? = null,
    /** 직접 지정한 대표 썸네일 이미지 주소이며, 지정하지 않으면 null입니다. */
    @field:Size(max = 2000) val thumbnailUrl: String? = null,
)

/** null이거나 공백이면 제목을 기준으로 슬러그를 다시 생성합니다. */
data class ChangePostSlugRequest(@field:Size(max = 200) val slug: String? = null)

data class ErrorResponse(val code: String, val message: String)
