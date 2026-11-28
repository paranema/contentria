package com.contentria.app.batch

import org.springframework.batch.core.BatchStatus
import org.springframework.batch.core.job.Job
import org.springframework.batch.core.job.parameters.JobParametersBuilder
import org.springframework.batch.core.launch.JobOperator
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource

/**
 * 모든 배치 잡 통합 테스트가 단일 Spring 컨텍스트를 공유하기 위한 기반 클래스입니다.
 * 시작 시 자동 실행을 끄고 각 테스트가 대상 잡만 실행하며, 하위 클래스는 별도의 @DynamicPropertySource를 두지 않습니다.
 */
@SpringBootTest(properties = ["spring.batch.job.enabled=false"])
abstract class BatchIntegrationTest {

    @Autowired
    private lateinit var jobOperator: JobOperator

    /** 매 스케줄 실행과 동일하게 새 파라미터로 [job]을 1회 실행합니다. */
    protected fun run(job: Job): BatchStatus =
        jobOperator.start(job, JobParametersBuilder().addLong("run", System.nanoTime()).toJobParameters()).status

    companion object {
        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) = BatchTestEnvironment.register(registry)
    }
}
