package com.contentria.media.application.service

import com.contentria.media.application.provided.CompleteImageUploadUseCase
import com.contentria.media.application.provided.DeleteImageUseCase
import com.contentria.media.application.provided.ImageView
import com.contentria.media.application.provided.MediaUseCaseException
import com.contentria.media.application.provided.PrepareImageUploadCommand
import com.contentria.media.application.provided.PrepareImageUploadUseCase
import com.contentria.media.application.provided.PreparedImageUpload
import com.contentria.media.application.required.ImageCleaner
import com.contentria.media.application.required.MediaRepository
import com.contentria.media.application.required.ObjectStorage
import com.contentria.media.domain.image.ImageFormat
import com.contentria.media.domain.image.Media
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/**
 * 이미지 업로드 준비·완료·삭제를 처리하는 서비스입니다 (`docs/contexts/media/01-rules.md`, 흐름 1, 2, 5).
 * 네트워크 I/O 동안 DB 커넥션을 점유하지 않도록 스토리지 호출은 트랜잭션 밖에서 수행하며,
 * 작업 순서를 제어해 중간 실패 시에도 파일 없는 레코드나 배치 잡이 레코드를 통해 회수할 수 있는 파일만 남도록 보장합니다.
 */
@Service
class ImageUploadService(
    private val media: MediaRepository,
    private val storage: ObjectStorage,
    private val cleaner: ImageCleaner,
    private val addresses: ImageAddresses,
    private val policy: UploadPolicy,
    private val transactions: TransactionTemplate,
    private val clock: Clock,
) : PrepareImageUploadUseCase, CompleteImageUploadUseCase, DeleteImageUseCase {

    override fun prepare(command: PrepareImageUploadCommand): PreparedImageUpload {
        val image = Media.prepare(command.uploaderId, command.contentType, command.sizeBytes, command.fileName)
        transactions.executeWithoutResult {
            // 동시에 요청된 두 업로드가 합산 한도를 미세하게 넘을 수 있으나, 이 제한은 정밀 원장이 아닌 남용 방지 가드입니다.
            val used = media.sumSizePreparedSince(command.uploaderId, startOfToday())
            if (used + image.sizeBytes > DAILY_LIMIT_BYTES) throw MediaUseCaseException.DailyLimitReached()
            media.save(image)
        }
        val uploadUrl = storage.uploadUrl(image.storedKey, image.format.contentType, image.sizeBytes, policy.uploadUrlValidFor)
        return PreparedImageUpload(image.id, uploadUrl.toString(), addresses.urlOf(image), clock.instant().plus(policy.uploadUrlValidFor))
    }

    override fun complete(uploaderId: UUID, mediaId: UUID): ImageView {
        val image = mine(uploaderId, mediaId)
        if (image.isReady()) return view(image)

        val file = storage.read(image.storedKey) ?: throw MediaUseCaseException.UploadMissing()
        if (file.size.toLong() != image.sizeBytes || !image.format.matches(file.copyOf(minOf(file.size, ImageFormat.HEADER_BYTES)))) {
            reject(image)
        }
        if (image.format == ImageFormat.JPEG) {
            val cleaned = cleaner.jpegWithoutMetadata(file) ?: reject(image)
            storage.write(image.storedKey, cleaned, image.format.contentType)
        }

        return transactions.execute {
            val current = media.findById(mediaId) ?: throw MediaUseCaseException.ImageNotFound()
            current.complete(clock.instant())
            view(current)
        }!!
    }

    override fun delete(uploaderId: UUID, mediaId: UUID) {
        val image = mine(uploaderId, mediaId)
        image.requireDeletable()
        // 레코드를 먼저 지운 뒤 파일 삭제가 실패하면 파일을 추적할 방법이 사라지므로 스토리지 파일을 먼저 삭제합니다.
        storage.delete(image.storedKey)
        transactions.executeWithoutResult { media.findById(mediaId)?.let(media::delete) }
    }

    /** 선언한 형식이나 크기와 다른 파일은 스토리지 객체와 DB 레코드를 모두 삭제한 뒤 예외를 던집니다 (`흐름 2의 4번`). */
    private fun reject(image: Media): Nothing {
        storage.delete(image.storedKey)
        transactions.executeWithoutResult { media.findById(image.id)?.let(media::delete) }
        throw MediaUseCaseException.ContentMismatch()
    }

    private fun mine(uploaderId: UUID, mediaId: UUID): Media =
        media.findById(mediaId)?.takeIf { it.isUploadedBy(uploaderId) } ?: throw MediaUseCaseException.ImageNotFound()

    private fun view(image: Media) =
        ImageView(image.id, addresses.urlOf(image), image.format.contentType, image.sizeBytes, image.fileName)

    private fun startOfToday() = LocalDate.now(clock.withZone(SEOUL)).atStartOfDay(SEOUL).toInstant()

    companion object {
        /** 한국 표준시(KST) 기준 회원 1인의 일일 이미지 업로드 허용 용량입니다 (`01-rules`, 처음 정하는 값). */
        const val DAILY_LIMIT_BYTES = 100L * 1024 * 1024

        private val SEOUL: ZoneId = ZoneId.of("Asia/Seoul")
    }
}

/** 브라우저가 파일을 업로드할 수 있는 Presigned URL 유효 시간 설정입니다. */
data class UploadPolicy(val uploadUrlValidFor: Duration)
