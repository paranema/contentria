package com.contentria.media.adapter.provided.web

import com.contentria.media.application.provided.PrepareVideoUploadCommand
import com.contentria.media.application.provided.PrepareVideoUploadUseCase
import com.contentria.media.application.provided.PreparedVideoUpload
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** 영상 업로드 준비 HTTP 엔드포인트입니다 (`docs/contexts/media/01-rules.md`, 흐름 V1). 원본 파일은 브라우저가 Presigned URL로 스토리지에 직접 업로드합니다. */
@RestController
class VideoUploadController(private val prepare: PrepareVideoUploadUseCase) {

    @PostMapping("/media/videos/uploads")
    fun prepare(@AuthenticationPrincipal accountId: UUID, @RequestBody request: PrepareUploadRequest): ResponseEntity<PreparedVideoUpload> =
        ResponseEntity.status(HttpStatus.CREATED)
            .body(prepare.prepare(PrepareVideoUploadCommand(accountId, request.contentType, request.sizeBytes, request.fileName)))
}
