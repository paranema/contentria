package com.contentria.media.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.net.URI
import java.nio.file.Path
import java.time.Duration

/** 영상 변환 워커 설정입니다 (`docs/operations/cloudflare-video-pipeline.md#워커-설정`). 비밀값 항목에는 기본값을 두지 않습니다. */
@ConfigurationProperties("contentria.media.worker")
data class MediaWorkerProperties(
    val queue: Queue,
    val transcode: Transcode = Transcode(),
) {
    /** Cloudflare Queues `http_pull` 컨슈머 설정이며, [apiToken]에는 해당 계정의 Queues 편집 권한이 필요합니다. */
    data class Queue(
        val accountId: String,
        val queueId: String,
        val apiToken: String,
        val baseUrl: URI = URI.create("https://api.cloudflare.com/client/v4"),
        /** 진행 중인 변환 작업이 중복 배분되지 않도록 최대 트랜스코딩 소요 시간보다 길게 설정합니다. */
        val visibilityTimeout: Duration = Duration.ofMinutes(30),
        /** 워커당 한 번에 하나의 변환 작업만 가져옵니다. */
        val batchSize: Int = 1,
    )

    data class Transcode(
        val ffmpegPath: String = "ffmpeg",
        val ffprobePath: String = "ffprobe",
        /** 허용하는 최대 영상 길이이며 기본값은 5분입니다 (`01-rules`). */
        val maxDuration: Duration = Duration.ofMinutes(5),
        val segmentSeconds: Int = 6,
        /** 단일 `ffmpeg` 실행의 최대 허용 시간이며 실제 최장 변환 시간보다 여유 있게 설정합니다. */
        val processTimeout: Duration = Duration.ofMinutes(20),
        /** 원본 및 변환 산출물을 두는 임시 작업 디렉터리이며, `null`이면 JVM 기본 임시 디렉터리를 사용합니다. */
        val workDir: Path? = null,
    )
}
