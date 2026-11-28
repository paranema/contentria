package com.contentria.app.worker

import com.contentria.media.config.MediaCoreConfiguration
import com.contentria.media.config.MediaQueueConfiguration
import org.springframework.boot.WebApplicationType
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import java.time.Clock
import java.time.Duration

/**
 * 상시 실행되는 영상 변환 워커입니다(docs/architecture/01-module-structure.md, 배포 단위).
 * HTTP 서버 없이 큐에서 업로드 알림을 가져와 변환하며, 실행 환경에 ffmpeg와 ffprobe가 필요합니다.
 */
@SpringBootApplication
@Import(MediaCoreConfiguration::class, MediaQueueConfiguration::class)
class WorkerApplication {

    /** 프로세스가 호스팅하는 모든 컨텍스트가 공유하는 마이크로초 정밀도 시계입니다. */
    @Bean
    fun clock(): Clock = Clock.tick(Clock.systemUTC(), Duration.ofNanos(1_000))
}

fun main(args: Array<String>) {
    runApplication<WorkerApplication>(*args) {
        setWebApplicationType(WebApplicationType.NONE)
    }
}
