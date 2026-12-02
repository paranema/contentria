package com.contentria.media.application.service

import com.contentria.media.application.provided.TranscodeVideoUseCase
import com.contentria.media.application.provided.TranscodingOutcome
import com.contentria.media.application.required.NotAVideo
import com.contentria.media.application.required.ObjectStorage
import com.contentria.media.application.required.TranscodeJob
import com.contentria.media.application.required.Transcoder
import com.contentria.media.application.required.VideoRepository
import org.slf4j.LoggerFactory
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock

/**
 * 영상 트랜스코딩을 조율하는 서비스입니다 (`docs/contexts/media/01-rules.md`, 흐름 V2).
 * 수 분이 걸리는 트랜스코딩 작업은 트랜잭션 밖에서 실행하고 전후 상태 변경만 짧은 트랜잭션으로 처리합니다.
 * 트랜스코더는 워커에만 존재하므로 컴포넌트 스캔 대신 워커 전용 설정 클래스에서 직접 빈으로 생성합니다.
 */
class VideoTranscodingService(
    private val videos: VideoRepository,
    private val transcoder: Transcoder,
    private val storage: ObjectStorage,
    private val transactions: TransactionTemplate,
    private val clock: Clock,
) : TranscodeVideoUseCase {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun handle(rawKey: String): TranscodingOutcome {
        // 흐름 V2의 1, 2번: 대상 영상을 조회하여 변환 시작 상태로 전환합니다.
        val job = transactions.execute {
            val video = videos.findByRawKey(rawKey) ?: return@execute null
            if (!video.startTranscoding(clock.instant())) return@execute null
            TranscodeJob(video.id, video.rawKey, video.outputPrefix)
        } ?: return TranscodingOutcome.SKIPPED

        val startedNanos = System.nanoTime()
        log.info("Video transcoding started: videoId={}, rawKey={}", job.videoId, job.rawKey)

        val result = try {
            transcoder.transcode(job)
        } catch (e: NotAVideo) {
            // 흐름 V2의 3번: 재시도로 복구할 수 없는 입력이므로 즉시 실패 상태로 기록합니다.
            transactions.executeWithoutResult { videos.findById(job.videoId)?.fail(e.message ?: "not a video") }
            log.warn("Video transcoding rejected permanently: videoId={}, reason={}", job.videoId, e.message)
            return TranscodingOutcome.FAILED
        }
        // 흐름 V2의 5번: 변환 산출물 메타데이터를 기록하고 완료 상태로 전환합니다.
        transactions.executeWithoutResult { videos.findById(job.videoId)?.complete(result) }
        val elapsedMs = (System.nanoTime() - startedNanos) / 1_000_000
        log.info(
            "Video transcoding completed: videoId={}, resolution={}x{}, durationMs={}, elapsedMs={}",
            job.videoId,
            result.width,
            result.height,
            result.durationMs,
            elapsedMs,
        )
        try {
            // 스트리밍 변환이 끝난 원본은 더 이상 필요 없으므로 삭제하며, 실패하더라도 추후 정리 잡이 회수합니다.
            storage.delete(job.rawKey)
        } catch (e: RuntimeException) {
            log.warn("Original of video {} not deleted after transcoding", job.videoId, e)
        }
        return TranscodingOutcome.COMPLETED
    }
}
