package com.contentria.media.application.required

import com.contentria.media.domain.video.TranscodedVideo
import java.util.UUID

/**
 * 원본 영상이 버킷에 업로드되었을 때 알림을 전달받는 메시지 큐 포트입니다 (`docs/contexts/media/02-implementation.md`, 영상).
 * 확인(ack)되지 않은 메시지는 가시성 타임아웃 이후 다시 전달되며, 3회 시도 후에도 처리되지 않으면 데드레터 큐(DLQ)로 격리됩니다.
 */
interface VideoQueue {
    fun pull(): List<QueuedObject>
    fun ack(receipt: String)
}

/** [action]은 버킷 이벤트 동작이며, 새 객체 업로드 시 `"PutObject"` 또는 `"CompleteMultipartUpload"` 값을 가집니다. */
data class QueuedObject(val receipt: String, val key: String, val action: String)

/** 원본 영상을 HLS 스트리밍 파일과 포스터 이미지로 변환해 영상의 출력 프리픽스 하위에 저장하는 포트입니다. */
interface Transcoder {
    /** 재시도로 해결할 수 없는 잘못된 입력은 [NotAVideo]를 던지며, 그 외 예외는 일시적 오류로서 재시도 대상입니다. */
    fun transcode(job: TranscodeJob): TranscodedVideo
}

data class TranscodeJob(val videoId: UUID, val rawKey: String, val outputPrefix: String)

/** 영상 파일이 아니거나 최대 허용 길이를 초과했을 때 발생하는 예외입니다 (`01-rules` 흐름 V2의 3번). */
class NotAVideo(reason: String) : RuntimeException(reason)
