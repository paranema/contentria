package com.contentria.media.application.provided

import java.time.Instant
import java.util.UUID

/** 영상 업로드를 준비합니다 (`docs/contexts/media/01-rules.md`, 흐름 V1). 별도 완료 호출 없이 스토리지에 파일이 올라가면 자동으로 트랜스코딩이 시작됩니다. */
interface PrepareVideoUploadUseCase {
    fun prepare(command: PrepareVideoUploadCommand): PreparedVideoUpload
}

data class PrepareVideoUploadCommand(
    val uploaderId: UUID,
    val contentType: String,
    val sizeBytes: Long,
    val fileName: String,
)

/** [expiresAt] 이전에 선언한 Content-Type으로 [uploadUrl]에 파일을 PUT 업로드하며, 게시글에는 [videoId]를 첨부합니다. */
data class PreparedVideoUpload(val videoId: UUID, val uploadUrl: String, val expiresAt: Instant)
