package com.contentria.media.api

import java.util.UUID

/**
 * 게시글이 사용하는 이미지의 첨부 상태를 유지합니다 (`docs/contexts/media/01-rules.md`, 흐름 3, 4).
 * 퍼블리싱 컨텍스트가 게시글 저장·삭제 트랜잭션 커밋 이후 호출하며, 쓰기 작업이지만 동기 호출로 처리합니다 (`docs/strategic/04-context-map.md`, 동기 호출).
 */
interface PostImageAttachments {

    /**
     * [imageUrls] 중 [ownerId]가 업로드를 완료한 이미지를 [postId]에 연결하고, 게시글에 더 이상 쓰이지 않는 기존 이미지의 연결을 해제합니다.
     * 미디어 컨텍스트 소속이 아닌 주소는 무시하며, 동일한 인자로 반복 호출해도 결과가 달라지지 않는 멱등 연산입니다.
     */
    fun syncPostImages(postId: UUID, ownerId: UUID, imageUrls: Collection<String>)

    /** 삭제된 게시글에 연결된 이미지와 영상의 연결을 모두 해제하여, 어떤 게시글에서도 쓰이지 않는 미디어를 정리 대상에 포함시킵니다. */
    fun releasePostImages(postId: UUID)
}

/** 게시글 목록·공유 미리보기용으로 검증된 대표 썸네일 후보 정보입니다. */
data class PostThumbnail(
    /** 작성자가 직접 지정한 URL이 해당 게시글에 연결된 완료 이미지일 때의 주소입니다. */
    val customUrl: String?,
    /** 게시글에 연결된 완료 이미지 중 기본 대표(최초 업로드) 이미지 주소입니다. */
    val fallbackUrl: String?,
)

/** 목록 화면 썸네일 구성을 위해 게시글에 연결된 완료 이미지 중 지정 썸네일과 기본 대표 이미지 주소를 일괄 조회합니다. 게시글 공개 여부는 호출자가 검증합니다. */
interface GetPostThumbnailsQuery {
    /** 연결된 완료 이미지가 없는 게시글은 결과 맵에서 제외됩니다. */
    fun thumbnailsOf(
        postIds: Set<UUID>,
        preferredUrls: Map<UUID, String> = emptyMap(),
    ): Map<UUID, PostThumbnail>
}
