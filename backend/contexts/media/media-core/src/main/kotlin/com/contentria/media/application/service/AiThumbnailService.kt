package com.contentria.media.application.service

import com.contentria.media.application.provided.AiThumbnailQuota
import com.contentria.media.application.provided.GenerateAiThumbnailCommand
import com.contentria.media.application.provided.GenerateAiThumbnailUseCase
import com.contentria.media.application.provided.GeneratedAiThumbnail
import com.contentria.media.application.provided.MediaUseCaseException
import com.contentria.media.application.required.MediaRepository
import com.contentria.media.application.required.ObjectStorage
import com.contentria.media.application.required.ThumbnailGenerationLogRepository
import com.contentria.media.application.required.ThumbnailGenerator
import com.contentria.media.domain.image.ImageFormat
import com.contentria.media.domain.image.Media
import com.contentria.media.domain.image.ThumbnailGenerationLog
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/**
 * 글 제목과 요약을 바탕으로 AI 대표 썸네일을 생성해 R2 스토리지와 `media` 테이블에 저장하는 서비스입니다.
 * 외부 이미지 생성 API 호출과 스토리지 업로드는 DB 트랜잭션 밖에서 수행해 커넥션 점유를 최소화하며,
 * 생성된 이미지는 `READY(unattachedSince = now)` 상태로 저장되어 게시글에 연결되지 않으면 7일 뒤 배치 잡이 자동 정리합니다.
 */
@Service
class AiThumbnailService(
    private val media: MediaRepository,
    private val logs: ThumbnailGenerationLogRepository,
    private val storage: ObjectStorage,
    private val generator: ThumbnailGenerator,
    private val addresses: ImageAddresses,
    private val policy: AiThumbnailPolicy,
    private val transactions: TransactionTemplate,
    private val clock: Clock,
) : GenerateAiThumbnailUseCase {

    override fun quota(accountId: UUID): AiThumbnailQuota {
        val used = logs.countSince(accountId, startOfToday()).toInt()
        val remaining = (policy.dailyLimit - used).coerceAtLeast(0)
        return AiThumbnailQuota(
            usedToday = used,
            remainingToday = remaining,
            dailyLimit = policy.dailyLimit,
            enabled = generator.isEnabled,
        )
    }

    override fun generate(command: GenerateAiThumbnailCommand): GeneratedAiThumbnail {
        if (!generator.isEnabled) {
            throw MediaUseCaseException.AiThumbnailDisabled()
        }
        val title = command.title.trim()
        if (title.length < MIN_TITLE_LENGTH) {
            throw MediaUseCaseException.AiThumbnailTitleTooShort()
        }
        val summary = command.summary?.trim()?.take(MAX_SUMMARY_LENGTH)?.takeIf(String::isNotEmpty)

        val usedBefore = logs.countSince(command.accountId, startOfToday()).toInt()
        if (usedBefore >= policy.dailyLimit) {
            throw MediaUseCaseException.AiThumbnailDailyLimitReached(policy.dailyLimit)
        }

        val imageBytes = generator.generatePng(title, summary)
            ?: throw MediaUseCaseException.AiThumbnailGenerationFailed()
        if (imageBytes.size.toLong() !in 1..Media.MAX_SIZE_BYTES) {
            throw MediaUseCaseException.AiThumbnailGenerationFailed()
        }
        val header = imageBytes.copyOf(minOf(imageBytes.size, ImageFormat.HEADER_BYTES))
        val format = SUPPORTED_FORMATS.firstOrNull { it.matches(header) }
            ?: throw MediaUseCaseException.AiThumbnailGenerationFailed()

        val image = Media.prepare(
            uploaderId = command.accountId,
            contentType = format.contentType,
            sizeBytes = imageBytes.size.toLong(),
            fileName = "ai-thumbnail.${format.extension}",
        )
        storage.write(image.storedKey, imageBytes, format.contentType)

        return try {
            transactions.execute {
                val now = clock.instant()
                val currentUsed = logs.countSince(command.accountId, startOfToday()).toInt()
                if (currentUsed >= policy.dailyLimit) {
                    throw MediaUseCaseException.AiThumbnailDailyLimitReached(policy.dailyLimit)
                }
                image.complete(now)
                media.save(image)
                logs.save(ThumbnailGenerationLog.record(command.accountId, now))
                val remaining = (policy.dailyLimit - (currentUsed + 1)).coerceAtLeast(0)
                GeneratedAiThumbnail(
                    mediaId = image.id,
                    imageUrl = addresses.urlOf(image),
                    remainingToday = remaining,
                    dailyLimit = policy.dailyLimit,
                )
            }!!
        } catch (ex: RuntimeException) {
            runCatching { storage.delete(image.storedKey) }
            throw ex
        }
    }

    private fun startOfToday() = LocalDate.now(clock.withZone(SEOUL)).atStartOfDay(SEOUL).toInstant()

    companion object {
        const val MIN_TITLE_LENGTH = 5
        private const val MAX_SUMMARY_LENGTH = 300
        private val SEOUL: ZoneId = ZoneId.of("Asia/Seoul")
        private val SUPPORTED_FORMATS = listOf(ImageFormat.PNG, ImageFormat.JPEG, ImageFormat.WEBP)
    }
}

/** 회원 1인의 일일(KST) AI 썸네일 생성 허용 횟수 설정입니다. */
data class AiThumbnailPolicy(val dailyLimit: Int)
