package com.contentria.media.application.service

import com.contentria.media.application.provided.CleanUpImagesUseCase
import com.contentria.media.application.provided.CleanupReport
import com.contentria.media.application.required.MediaRepository
import com.contentria.media.application.required.ObjectStorage
import com.contentria.media.domain.image.Media
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.util.UUID

/**
 * 만료되거나 미사용인 이미지를 정리하는 서비스입니다 (`docs/contexts/media/01-rules.md`, 흐름 6).
 * 이미지마다 행 잠금을 잡는 개별 트랜잭션으로 실행하여 만료 여부를 다시 확인한 뒤, 스토리지 파일을 먼저 지우고 DB 레코드를 삭제합니다.
 * 파일 삭제에 실패하면 레코드를 남겨 다음 실행에서 재시도하므로, 파일만 고아 상태로 남고 레코드가 먼저 사라지는 일을 방지합니다.
 *
 * 일반 요청 경로와 달리 배치 작업은 대기 중인 요청자가 없고 파일 삭제가 끝날 때까지 행 잠금을 유지해야 하므로 트랜잭션 안에서 스토리지를 호출합니다.
 */
@Service
class ImageCleanupService(
    private val media: MediaRepository,
    private val storage: ObjectStorage,
    private val transactions: TransactionTemplate,
    private val clock: Clock,
) : CleanUpImagesUseCase {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun cleanUp(): CleanupReport {
        val now = clock.instant()
        val candidates = media.findExpiredUploadIds(now.minus(Media.UPLOAD_EXPIRY)) +
            media.findUnusedIds(now.minus(Media.UNUSED_EXPIRY))
        var removed = 0
        var failed = 0
        for (id in candidates.distinct()) {
            try {
                if (remove(id)) removed++
            } catch (e: RuntimeException) {
                failed++
                log.warn("Image {} not cleaned up; its record stays for the next run", id, e)
            }
        }
        return CleanupReport(removed, failed)
    }

    private fun remove(id: UUID): Boolean = transactions.execute {
        val image = media.findLockedById(id)
        // 후보 조회 이후 잠금 획득 전에 게시글에 연결되었거나 업로드 완료·삭제된 이미지는 정리 대상에서 제외합니다.
        if (image == null || !image.isExpired(clock.instant())) return@execute false
        storage.delete(image.storedKey)
        media.delete(image)
        true
    }!!
}
