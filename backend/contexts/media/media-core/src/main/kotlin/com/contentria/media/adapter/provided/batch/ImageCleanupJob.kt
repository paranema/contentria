package com.contentria.media.adapter.provided.batch

import com.contentria.media.application.provided.CleanUpImagesUseCase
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
 * `apps/batch`가 스케줄에 따라 단발성으로 실행하는 이미지 정리 잡입니다 (`docs/contexts/media/01-rules.md`, 흐름 6).
 * 유스케이스 내부에서 이미지마다 개별 트랜잭션을 사용하므로 스텝 자체에는 트랜잭션을 걸지 않습니다.
 * 삭제에 실패한 이미지가 하나라도 있으면 잡을 실패 처리하여 스케줄 실행 결과에 드러내며, 남은 이미지는 다음 실행에서 재시도합니다.
 */
@Configuration(proxyBeanMethods = false)
class ImageCleanupJob {

    private val log = LoggerFactory.getLogger(javaClass)

    @Bean
    fun mediaImageCleanupJob(jobRepository: JobRepository, cleanup: CleanUpImagesUseCase): Job {
        val step = StepBuilder(STEP, jobRepository)
            .tasklet({ contribution, _ ->
                val report = cleanup.cleanUp()
                contribution.incrementWriteCount(report.removed.toLong())
                log.info("Image cleanup: removed {}, failed {}", report.removed, report.failed)
                check(report.failed == 0) { "${report.failed} images could not be cleaned up; they stay for the next run" }
                RepeatStatus.FINISHED
            }, ResourcelessTransactionManager())
            .build()
        return JobBuilder(NAME, jobRepository).start(step).build()
    }

    companion object {
        const val NAME = "mediaImageCleanup"
        private const val STEP = "mediaImageCleanupStep"
    }
}
