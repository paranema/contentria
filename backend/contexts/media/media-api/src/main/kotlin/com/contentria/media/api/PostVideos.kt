package com.contentria.media.api

import java.util.UUID

/**
 * 게시글에 첨부된 영상의 연결 상태를 유지합니다 (`docs/contexts/media/01-rules.md`, 흐름 V3).
 * 퍼블리싱 컨텍스트가 게시글 저장 트랜잭션 커밋 이후 영상 ID(또는 `null`)와 함께 호출합니다.
 * 삭제된 게시글의 영상 연결 해제는 이미지와 영상을 함께 해제하는 [PostImageAttachments.releasePostImages]에서 담당합니다.
 */
interface PostVideoAttachments {
    fun syncPostVideo(postId: UUID, ownerId: UUID, videoId: UUID?)
}

/** 게시글 화면 조합을 위해 독자에게 노출할 영상 정보를 조회합니다 (`docs/contexts/media/01-rules.md`, 흐름 V4). 게시글 공개 여부는 호출자가 검증합니다. */
interface GetPostVideosQuery {
    /** 첨부된 영상이 없는 게시글은 결과 맵에서 제외됩니다. */
    fun videosOf(postIds: Set<UUID>): Map<UUID, PostVideo>
}

/** 재생 및 썸네일 주소는 영상이 [VideoState.COMPLETED] 상태일 때만 제공되며, 그 전에는 상태 정보만 담깁니다. */
data class PostVideo(
    val videoId: UUID,
    val state: VideoState,
    val masterUrl: String?,
    val posterUrl: String?,
    val durationMs: Long?,
    val width: Int?,
    val height: Int?,
)

enum class VideoState { TRANSCODING, COMPLETED, FAILED }
