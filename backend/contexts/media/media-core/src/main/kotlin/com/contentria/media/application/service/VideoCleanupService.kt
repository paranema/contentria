package com.contentria.media.application.service

import com.contentria.media.application.provided.CleanUpVideosUseCase
import com.contentria.media.application.provided.VideoCleanupReport
import com.contentria.media.application.required.ObjectStorage
import com.contentria.media.application.required.VideoRepository
import com.contentria.media.domain.video.Video
import com.contentria.media.domain.video.VideoStatus
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.Instant
import java.util.UUID

/**
 * 장기 정체된 영상과 미사용 영상을 정리하는 서비스입니다 (`docs/contexts/media/01-rules.md`, 흐름 V5).
 * [ImageCleanupService]와 동일하게 영상마다 행 잠금을 잡는 개별 트랜잭션 안에서 정리 대상을 재확인합니다.
 * 멈춘 변환 건을 먼저 실패 처리하므로, 동시에 미사용 기한도 지난 영상은 같은 실행 주기 안에 곧바로 삭제됩니다.
 *
 * DB 레코드보다 스토리지 파일(원본 파일 후 출력 프리픽스 하위 전체)을 먼저 삭제하며,
 * 어느 단계든 실패하면 레코드를 남겨 다음 실행에서 남은 파일부터 다시 삭제합니다.
 */
@Service
class VideoCleanupService(
    private val videos: VideoRepository,
    private val storage: ObjectStorage,
    private val transactions: TransactionTemplate,
    private val clock: Clock,
) : CleanUpVideosUseCase {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun cleanUp(): VideoCleanupReport {
        val now = clock.instant()
        var markedFailed = 0
        var removed = 0
        var failed = 0
        for (id in videos.findStuckIds(now.minus(Video.STUCK_AFTER))) {
            try {
                if (markFailed(id)) markedFailed++
            } catch (e: RuntimeException) {
                failed++
                log.warn("Stuck video {} not marked failed; it is tried again on the next run", id, e)
            }
        }
        for (id in videos.findUnusedIds(now.minus(Video.UNUSED_EXPIRY))) {
            try {
                if (remove(id)) removed++
            } catch (e: RuntimeException) {
                failed++
                log.warn("Video {} not cleaned up; its record stays for the next run", id, e)
            }
        }
        return VideoCleanupReport(markedFailed, removed, failed)
    }

    // 흐름 V5의 1번: 기준 시간을 넘겨 변환 중인 영상을 실패 상태로 전환합니다.
    private fun markFailed(id: UUID): Boolean = transactions.execute {
        val video = videos.findLockedById(id)
        if (video == null || !video.isStuck(clock.instant())) return@execute false
        video.fail("Transcoding did not finish within ${Video.STUCK_AFTER.toHours()} hours")
        true
    }!!

    // 흐름 V5의 2번: 미사용 기한이 지난 영상의 스토리지 파일과 DB 레코드를 삭제합니다.
    private fun remove(id: UUID): Boolean = transactions.execute {
        val video = videos.findLockedById(id)
        val now = clock.instant()
        // 후보 조회 이후 잠금 획득 전에 게시글에 연결되었거나 이미 삭제·변환 진행 중인 영상은 제외합니다.
        if (video == null || !video.isExpired(now) || isLive(video, now)) return@execute false
        storage.delete(video.rawKey)
        storage.deletePrefix(video.outputPrefix)
        videos.delete(video)
        true
    }!!

    /**
     * 워커가 현재 출력 파일을 기록 중인 영상을 삭제하면 스토리지에 고아 파일이 남을 수 있으므로 건너뜁니다.
     * 해당 영상이 정체 기준 시간을 넘기면 실패 처리된 뒤 다음 실행에서 정리됩니다.
     */
    private fun isLive(video: Video, now: Instant): Boolean = video.status == VideoStatus.PROCESSING && !video.isStuck(now)
}
