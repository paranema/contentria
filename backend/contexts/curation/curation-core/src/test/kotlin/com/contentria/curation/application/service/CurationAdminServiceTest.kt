package com.contentria.curation.application.service

import com.contentria.curation.application.provided.CollectAssemblyBillsResult
import com.contentria.curation.application.provided.CollectAssemblyBillsUseCase
import com.contentria.curation.application.provided.CollectGithubTrendsResult
import com.contentria.curation.application.provided.CollectGithubTrendsUseCase
import com.contentria.curation.application.provided.CollectHackerNewsResult
import com.contentria.curation.application.provided.CollectHackerNewsUseCase
import com.contentria.curation.application.provided.CollectPolicyNewsResult
import com.contentria.curation.application.provided.CollectPolicyNewsUseCase
import com.contentria.curation.application.provided.CollectTechJobsResult
import com.contentria.curation.application.provided.CollectTechJobsUseCase
import com.contentria.curation.application.provided.CurationRunStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class CurationAdminServiceTest {

    private val clock = Clock.fixed(Instant.parse("2026-12-28T00:00:00Z"), ZoneOffset.UTC)

    @Test
    fun `실행 중인 큐레이션 작업은 중복 클릭해도 한 번만 실행되고 완료 시 100%로 갱신된다`() {
        val runCount = AtomicInteger(0)
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val done = CountDownLatch(1)

        val service = CurationAdminService(
            githubTrends = object : CollectGithubTrendsUseCase {
                override fun collectDaily(targetDate: LocalDate?) =
                    CollectGithubTrendsResult(LocalDate.of(2026, 12, 28), 0, 0, 0, 0)
            },
            hackerNews = object : CollectHackerNewsUseCase {
                override fun collectDaily(targetDate: LocalDate?) =
                    CollectHackerNewsResult(LocalDate.of(2026, 12, 28), 0, 0, 0, 0)
            },
            policyNews = object : CollectPolicyNewsUseCase {
                override fun collectDaily(targetDate: LocalDate?) =
                    CollectPolicyNewsResult(LocalDate.of(2026, 12, 28), 0, 0, 0, 0)
            },
            assemblyBills = object : CollectAssemblyBillsUseCase {
                override fun collectDaily(targetDate: LocalDate?) =
                    CollectAssemblyBillsResult(LocalDate.of(2026, 12, 28), 0, 0, 0, 0)
            },
            techJobs = object : CollectTechJobsUseCase {
                override fun collectDaily(
                    onProgress: ((Int, Int, String) -> Unit)?,
                ): CollectTechJobsResult {
                    runCount.incrementAndGet()
                    onProgress?.invoke(1, 2, "당근")
                    started.countDown()
                    release.await(3, TimeUnit.SECONDS)
                    onProgress?.invoke(2, 2, "완료")
                    return CollectTechJobsResult(2, 10, 3, 1)
                }
            },
            clock = clock,
        )
        val pool = Executors.newSingleThreadExecutor()
        service.executor = { task ->
            pool.execute {
                task.run()
                done.countDown()
            }
        }

        try {
            val first = service.trigger("tech-jobs")
            assertThat(first.status).isEqualTo(CurationRunStatus.RUNNING)
            assertThat(started.await(3, TimeUnit.SECONDS)).isTrue()

            // 실행 중 중복 요청은 무시하고 RUNNING 상태를 그대로 반환해야 합니다.
            val second = service.trigger("tech-jobs")
            assertThat(second.status).isEqualTo(CurationRunStatus.RUNNING)

            release.countDown()
            assertThat(done.await(3, TimeUnit.SECONDS)).isTrue()

            assertThat(runCount.get()).isEqualTo(1)
            val finalStatus = service.getStatuses().first { it.type == "tech-jobs" }
            assertThat(finalStatus.status).isEqualTo(CurationRunStatus.COMPLETED)
            assertThat(finalStatus.percent).isEqualTo(100)
            assertThat(finalStatus.message).contains("10건")
        } finally {
            pool.shutdownNow()
            service.destroy()
        }
    }

    @Test
    fun `서로 다른 큐레이션 유형을 동시에 요청해도 기본 단일 워커에서 순차 실행된다`() {
        val firstStarted = CountDownLatch(1)
        val releaseFirst = CountDownLatch(1)
        val secondDone = CountDownLatch(1)
        val activeCount = AtomicInteger(0)
        val maxConcurrent = AtomicInteger(0)

        val service = CurationAdminService(
            githubTrends = object : CollectGithubTrendsUseCase {
                override fun collectDaily(targetDate: LocalDate?): CollectGithubTrendsResult {
                    val active = activeCount.incrementAndGet()
                    maxConcurrent.accumulateAndGet(active, ::maxOf)
                    firstStarted.countDown()
                    releaseFirst.await(3, TimeUnit.SECONDS)
                    activeCount.decrementAndGet()
                    return CollectGithubTrendsResult(LocalDate.of(2026, 12, 28), 3, 1, 2, 0)
                }
            },
            hackerNews = object : CollectHackerNewsUseCase {
                override fun collectDaily(targetDate: LocalDate?): CollectHackerNewsResult {
                    val active = activeCount.incrementAndGet()
                    maxConcurrent.accumulateAndGet(active, ::maxOf)
                    activeCount.decrementAndGet()
                    secondDone.countDown()
                    return CollectHackerNewsResult(LocalDate.of(2026, 12, 28), 5, 2, 3, 0)
                }
            },
            policyNews = object : CollectPolicyNewsUseCase {
                override fun collectDaily(targetDate: LocalDate?) =
                    CollectPolicyNewsResult(LocalDate.of(2026, 12, 28), 0, 0, 0, 0)
            },
            assemblyBills = object : CollectAssemblyBillsUseCase {
                override fun collectDaily(targetDate: LocalDate?) =
                    CollectAssemblyBillsResult(LocalDate.of(2026, 12, 28), 0, 0, 0, 0)
            },
            techJobs = object : CollectTechJobsUseCase {
                override fun collectDaily(onProgress: ((Int, Int, String) -> Unit)?) =
                    CollectTechJobsResult(0, 0, 0, 0)
            },
            clock = clock,
        )

        try {
            service.trigger("github-trends")
            assertThat(firstStarted.await(3, TimeUnit.SECONDS)).isTrue()
            service.trigger("hacker-news")

            releaseFirst.countDown()
            assertThat(secondDone.await(3, TimeUnit.SECONDS)).isTrue()
            assertThat(maxConcurrent.get()).isEqualTo(1)
        } finally {
            service.destroy()
        }
    }

    @Test
    fun `작업 제출이 거부되면 RUNNING에 고착되지 않고 FAILED 상태로 전환된다`() {
        val service = CurationAdminService(
            githubTrends = object : CollectGithubTrendsUseCase {
                override fun collectDaily(targetDate: LocalDate?) =
                    CollectGithubTrendsResult(LocalDate.of(2026, 12, 28), 0, 0, 0, 0)
            },
            hackerNews = object : CollectHackerNewsUseCase {
                override fun collectDaily(targetDate: LocalDate?) =
                    CollectHackerNewsResult(LocalDate.of(2026, 12, 28), 0, 0, 0, 0)
            },
            policyNews = object : CollectPolicyNewsUseCase {
                override fun collectDaily(targetDate: LocalDate?) =
                    CollectPolicyNewsResult(LocalDate.of(2026, 12, 28), 0, 0, 0, 0)
            },
            assemblyBills = object : CollectAssemblyBillsUseCase {
                override fun collectDaily(targetDate: LocalDate?) =
                    CollectAssemblyBillsResult(LocalDate.of(2026, 12, 28), 0, 0, 0, 0)
            },
            techJobs = object : CollectTechJobsUseCase {
                override fun collectDaily(onProgress: ((Int, Int, String) -> Unit)?) =
                    CollectTechJobsResult(0, 0, 0, 0)
            },
            clock = clock,
        )
        service.executor = java.util.concurrent.Executor {
            throw java.util.concurrent.RejectedExecutionException("shutting down")
        }

        try {
            val result = service.trigger("github-trends")
            assertThat(result.status).isEqualTo(CurationRunStatus.FAILED)
            assertThat(result.message).contains("shutting down")
            assertThat(service.getStatuses().first { it.type == "github-trends" }.status)
                .isEqualTo(CurationRunStatus.FAILED)
        } finally {
            service.destroy()
        }
    }
}
