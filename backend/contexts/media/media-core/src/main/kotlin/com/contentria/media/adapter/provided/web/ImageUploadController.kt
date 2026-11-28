package com.contentria.media.adapter.provided.web

import com.contentria.media.application.provided.CompleteImageUploadUseCase
import com.contentria.media.application.provided.DeleteImageUseCase
import com.contentria.media.application.provided.ImageView
import com.contentria.media.application.provided.PrepareImageUploadCommand
import com.contentria.media.application.provided.PrepareImageUploadUseCase
import com.contentria.media.application.provided.PreparedImageUpload
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/**
 * 이미지 업로드 준비·완료·삭제 HTTP 엔드포인트입니다 (`docs/contexts/media/01-rules.md`, 흐름 1, 2, 5).
 * 파일 바이너리는 이 컨트롤러를 거치지 않고 브라우저가 Presigned URL로 스토리지에 직접 업로드합니다.
 */
@RestController
class ImageUploadController(
    private val prepare: PrepareImageUploadUseCase,
    private val complete: CompleteImageUploadUseCase,
    private val delete: DeleteImageUseCase,
) {

    @PostMapping("/media/uploads")
    fun prepare(@AuthenticationPrincipal accountId: UUID, @RequestBody request: PrepareUploadRequest): ResponseEntity<PreparedImageUpload> =
        ResponseEntity.status(HttpStatus.CREATED)
            .body(prepare.prepare(PrepareImageUploadCommand(accountId, request.contentType, request.sizeBytes, request.fileName)))

    @PostMapping("/media/{id}/complete")
    fun complete(@AuthenticationPrincipal accountId: UUID, @PathVariable id: UUID): ImageView = complete.complete(accountId, id)

    @DeleteMapping("/media/{id}")
    fun delete(@AuthenticationPrincipal accountId: UUID, @PathVariable id: UUID): ResponseEntity<Void> {
        delete.delete(accountId, id)
        return ResponseEntity.noContent().build()
    }
}

data class PrepareUploadRequest(val contentType: String, val sizeBytes: Long, val fileName: String)
