package com.contentria.app.batch

import com.contentria.analytics.config.AnalyticsBatchConfiguration
import com.contentria.analytics.config.AnalyticsCoreConfiguration
import com.contentria.curation.config.CurationBatchConfiguration
import com.contentria.curation.config.CurationCoreConfiguration
import com.contentria.media.config.MediaBatchConfiguration
import com.contentria.media.config.MediaCoreConfiguration
import org.springframework.boot.SpringApplication
import org.springframework.boot.WebApplicationType
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import java.time.Clock
import java.time.Duration
import kotlin.system.exitProcess

/**
 * 단발성 배치 잡 실행 진입점입니다.
 * 복수의 잡이 등록되어 있으므로 스케줄러가 `--spring.batch.job.name=...` 또는 `BATCH_JOB_NAME`으로 대상 잡을 지정해 실행하고 종료 코드로 결과를 반환합니다.
 */
@SpringBootApplication
@Import(
    MediaCoreConfiguration::class,
    MediaBatchConfiguration::class,
    AnalyticsCoreConfiguration::class,
    AnalyticsBatchConfiguration::class,
    CurationCoreConfiguration::class,
    CurationBatchConfiguration::class,
)
class BatchApplication {

    /** 프로세스가 호스팅하는 모든 컨텍스트가 공유하는 마이크로초 정밀도 시계입니다. */
    @Bean
    fun clock(): Clock = Clock.tick(Clock.systemUTC(), Duration.ofNanos(1_000))
}

fun main(args: Array<String>) {
    val context = runApplication<BatchApplication>(*args) {
        setWebApplicationType(WebApplicationType.NONE)
    }
    exitProcess(SpringApplication.exit(context))
}
