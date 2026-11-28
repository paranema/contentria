package com.contentria.media.application.provided

import java.time.Instant
import java.util.UUID

// 이미지 업로드 준비·완료·삭제 유스케이스입니다 (`docs/contexts/media/01-rules.md`, 흐름 1, 2, 5). 모든 작업은 업로드한 회원 본인을 기준으로 수행됩니다.

interface PrepareImageUploadUseCase {
    fun prepare(command: PrepareImageUploadCommand): PreparedImageUpload
}

data class PrepareImageUploadCommand(
    val uploaderId: UUID,
    val contentType: String,
    val sizeBytes: Long,
    val fileName: String,
)

/** [expiresAt] 이전에 선언한 Content-Type으로 [uploadUrl]에 파일을 PUT 업로드하며, 게시글 본문에는 [imageUrl]을 사용합니다. */
data class PreparedImageUpload(
    val mediaId: UUID,
    val uploadUrl: String,
    val imageUrl: String,
    val expiresAt: Instant,
)

interface CompleteImageUploadUseCase {
    fun complete(uploaderId: UUID, mediaId: UUID): ImageView
}

interface DeleteImageUseCase {
    fun delete(uploaderId: UUID, mediaId: UUID)
}

data class ImageView(
    val mediaId: UUID,
    val imageUrl: String,
    val contentType: String,
    val sizeBytes: Long,
    val fileName: String,
)
