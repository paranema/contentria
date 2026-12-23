package com.contentria.curation.adapter.provided.batch

import com.contentria.curation.application.provided.CollectPolicyNewsUseCase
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
 * apps/batch에서 하루 한 번(KST 07:20) 실행하는 대한민국 정책브리핑 일간 정책뉴스 수집·요약 배치 잡입니다.
 */
@Configuration(proxyBeanMethods = false)
class PolicyNewsCollectionJob {

    private val log = LoggerFactory.getLogger(javaClass)

    @Bean
    fun curationPolicyNewsJob(
        jobRepository: JobRepository,
        collectUseCase: CollectPolicyNewsUseCase,
    ): Job {
        val step = StepBuilder(STEP, jobRepository)
            .tasklet({ contribution, _ ->
                val result = collectUseCase.collectDaily()
                contribution.incrementWriteCount(result.collectedCount.toLong())
                log.info(
                    "Policy news batch finished for {}: collected={}, freshSummaries={}, cachedSummaries={}, purged={}",
                    result.trendDate,
                    result.collectedCount,
                    result.summarizedCount,
                    result.cachedSummaryCount,
                    result.purgedEntriesCount,
                )
                RepeatStatus.FINISHED
            }, ResourcelessTransactionManager())
            .build()
        return JobBuilder(NAME, jobRepository).start(step).build()
    }

    companion object {
        const val NAME = "curationPolicyNews"
        private const val STEP = "curationPolicyNewsStep"
    }
}
