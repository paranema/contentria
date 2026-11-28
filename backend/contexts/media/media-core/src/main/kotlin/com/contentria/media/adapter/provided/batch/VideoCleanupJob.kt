package com.contentria.media.adapter.provided.batch

import com.contentria.media.application.provided.CleanUpVideosUseCase
import org.slf4j.LoggerFactory
import org.springframework.batch.core.job.Job
import org.springframework.batch.core.job.builder.JobBuilder
import org.springframework.batch.core.repository.JobRepository
import org.springframework.batch.core.step.builder.StepBuilder
import org.springframework.batch.infrastructure.repeat.RepeatStatus
import org.springframework.batch.infrastructure.support.transaction.ResourcelessTransactionManager
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/**
 * `apps/batch`가 스케줄에 따라 단발성으로 실행하는 영상 정리 잡입니다 (`docs/contexts/media/01-rules.md`, 흐름 V5).
 * [ImageCleanupJob]과 마찬가지로 유스케이스 내부에서 영상마다 개별 트랜잭션을 사용하며, 정리 실패 건이 있으면 잡을 실패 처리하여 실행 결과에 드러냅니다.
 */
@Configuration(proxyBeanMethods = false)
class VideoCleanupJob {

    private val log = LoggerFactory.getLogger(javaClass)

    @Bean
    fun mediaVideoCleanupJob(jobRepository: JobRepository, cleanup: CleanUpVideosUseCase): Job {
        val step = StepBuilder(STEP, jobRepository)
            .tasklet({ contribution, _ ->
                val report = cleanup.cleanUp()
                contribution.incrementWriteCount((report.markedFailed + report.removed).toLong())
                log.info("Video cleanup: marked failed {}, removed {}, failed {}", report.markedFailed, report.removed, report.failed)
                check(report.failed == 0) { "${report.failed} videos could not be cleaned up; they stay for the next run" }
                RepeatStatus.FINISHED
            }, ResourcelessTransactionManager())
            .build()
        return JobBuilder(NAME, jobRepository).start(step).build()
    }

    companion object {
        const val NAME = "mediaVideoCleanup"
        private const val STEP = "mediaVideoCleanupStep"
    }
}
