package com.contentria.media.application.provided

import java.util.UUID

/** 글 제목과 요약 정보를 바탕으로 AI 대표 썸네일을 생성하고 일일 잔여 횟수를 조회하는 유스케이스입니다. */
interface GenerateAiThumbnailUseCase {

    fun generate(command: GenerateAiThumbnailCommand): GeneratedAiThumbnail

    fun quota(accountId: UUID): AiThumbnailQuota
}

data class GenerateAiThumbnailCommand(
    val accountId: UUID,
    val title: String,
    val summary: String? = null,
)

data class GeneratedAiThumbnail(
    val mediaId: UUID,
    val imageUrl: String,
    val remainingToday: Int,
    val dailyLimit: Int,
)

data class AiThumbnailQuota(
    val usedToday: Int,
    val remainingToday: Int,
    val dailyLimit: Int,
    val enabled: Boolean,
)
