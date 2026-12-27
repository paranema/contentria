package com.contentria.curation.adapter.provided.batch

import com.contentria.curation.application.provided.CollectTechJobsUseCase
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
 * apps/batch에서 하루 한 번(KST 07:40) 실행하는 테크 기업 엔지니어링 채용 공고 수집 배치 잡입니다.
 */
@Configuration(proxyBeanMethods = false)
class TechJobCollectionJob {

    private val log = LoggerFactory.getLogger(javaClass)

    @Bean
    fun curationTechJobsJob(
        jobRepository: JobRepository,
        collectUseCase: CollectTechJobsUseCase,
    ): Job {
        val step = StepBuilder(STEP, jobRepository)
            .tasklet({ contribution, _ ->
                val result = collectUseCase.collectDaily()
                contribution.incrementWriteCount(result.openCount.toLong())
                log.info(
                    "Tech jobs batch finished: companies={}, open={}, newlyAdded={}, closed={}",
                    result.companiesScanned,
                    result.openCount,
                    result.newlyAddedCount,
                    result.closedCount,
                )
                RepeatStatus.FINISHED
            }, ResourcelessTransactionManager())
            .build()
        return JobBuilder(NAME, jobRepository).start(step).build()
    }

    companion object {
        const val NAME = "curationTechJobs"
        private const val STEP = "curationTechJobsStep"
    }
}
