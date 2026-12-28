package com.contentria.media.adapter.provided.web

import com.contentria.media.application.provided.AiThumbnailQuota
import com.contentria.media.application.provided.GenerateAiThumbnailCommand
import com.contentria.media.application.provided.GenerateAiThumbnailUseCase
import com.contentria.media.application.provided.GeneratedAiThumbnail
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** 게시글 대표 썸네일 AI 자동 생성 및 일일 잔여 횟수 조회 엔드포인트입니다. */
@RestController
@RequestMapping("/media/thumbnails/ai")
class AiThumbnailController(
    private val generateAiThumbnail: GenerateAiThumbnailUseCase,
) {

    @GetMapping("/quota")
    fun quota(@AuthenticationPrincipal accountId: UUID): AiThumbnailQuota =
        generateAiThumbnail.quota(accountId)

    @PostMapping
    fun generate(
        @AuthenticationPrincipal accountId: UUID,
        @RequestBody request: GenerateAiThumbnailRequest,
    ): ResponseEntity<GeneratedAiThumbnail> =
        ResponseEntity.status(HttpStatus.CREATED)
            .body(generateAiThumbnail.generate(GenerateAiThumbnailCommand(accountId, request.title, request.summary)))
}

data class GenerateAiThumbnailRequest(
    val title: String,
    val summary: String? = null,
)
