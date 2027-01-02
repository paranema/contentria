package com.contentria.curation.application.service

import com.contentria.curation.application.provided.CollectAssemblyBillsUseCase
import com.contentria.curation.application.provided.CollectGithubTrendsUseCase
import com.contentria.curation.application.provided.CollectHackerNewsUseCase
import com.contentria.curation.application.provided.CollectPolicyNewsUseCase
import com.contentria.curation.application.provided.CollectTechJobsUseCase
import com.contentria.curation.application.provided.CurationAdminUseCase
import com.contentria.curation.application.provided.CurationJobProgress
import com.contentria.curation.application.provided.CurationJobType
import com.contentria.curation.application.provided.CurationRunStatus
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.DisposableBean
import org.springframework.stereotype.Service
import java.time.Clock
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * 관리자 콘솔에서 요청한 큐레이션 수동 수집을 비동기로 실행하고 진행률을 추적합니다.
 * 동일 큐레이션 작업이 이미 실행 중이면 중복 실행하지 않고 현재 진행 상태를 그대로 반환합니다.
 *
 * 실행 경계:
 * - 현재는 단일 API 파드 운영을 전제로 API 프로세스 내부 단일 워커 스레드에서 수동 수집을 순차 실행해
 *   여러 수집이 동시에 돌며 API 힙·CPU를 과점하는 상황을 막고, 진행 상태는 인메모리로만 유지합니다.
 * - API 파드를 다중 복제본으로 확장하거나 수동 수집 부하를 API와 완전히 격리해야 할 시점에는
 *   Kubernetes Job 등 별도 배치 트리거로 분리합니다.
 */
@Service
class CurationAdminService(
    private val githubTrends: CollectGithubTrendsUseCase,
    private val hackerNews: CollectHackerNewsUseCase,
    private val policyNews: CollectPolicyNewsUseCase,
    private val assemblyBills: CollectAssemblyBillsUseCase,
    private val techJobs: CollectTechJobsUseCase,
    private val clock: Clock = Clock.systemUTC(),
) : CurationAdminUseCase, DisposableBean {

    private val log = LoggerFactory.getLogger(javaClass)
    private val ownedExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "curation-admin-manual").apply { isDaemon = true }
    }
    internal var executor: Executor = ownedExecutor

    private val states = ConcurrentHashMap<CurationJobType, CurationJobProgress>().apply {
        for (type in CurationJobType.entries) {
            put(type, idleState(type))
        }
    }

    override fun destroy() {
        ownedExecutor.shutdown()
    }

    override fun getStatuses(): List<CurationJobProgress> =
        CurationJobType.entries.map { states.getValue(it) }

    override fun trigger(typeKey: String): CurationJobProgress {
        val type = CurationJobType.fromKey(typeKey)
            ?: throw IllegalArgumentException("지원하지 않는 큐레이션 유형입니다: $typeKey")

        var startedByThisCall = false
        val current = states.compute(type) { _, prev ->
            if (prev != null && prev.status == CurationRunStatus.RUNNING) {
                prev
            } else {
                startedByThisCall = true
                CurationJobProgress(
                    type = type.key,
                    label = type.label,
                    schedule = type.schedule,
                    status = CurationRunStatus.RUNNING,
                    percent = 5,
                    message = "수집 대기열에 등록했습니다...",
                    startedAt = clock.instant(),
                    finishedAt = null,
                )
            }
        }!!

        if (startedByThisCall) {
            try {
                executor.execute { runCollection(type) }
            } catch (ex: Throwable) {
                log.error("Failed to schedule manual curation collection for {}: {}", type.key, ex.message, ex)
                val failed = CurationJobProgress(
                    type = type.key,
                    label = type.label,
                    schedule = type.schedule,
                    status = CurationRunStatus.FAILED,
                    percent = 0,
                    message = "수집 실행 등록 실패: ${ex.message ?: ex.javaClass.simpleName}",
                    startedAt = current.startedAt,
                    finishedAt = clock.instant(),
                )
                states[type] = failed
                return failed
            }
        }
        return current
    }

    private fun runCollection(type: CurationJobType) {
        val startedAt = states[type]?.startedAt ?: clock.instant()
        try {
            val summaryMessage = when (type) {
                CurationJobType.GITHUB_TRENDS -> {
                    updateProgress(type, 25, "GitHub 트렌드 저장소를 수집·요약하는 중입니다...", startedAt)
                    val res = githubTrends.collectDaily()
                    "완료: ${res.collectedCount}건 수집 (신규 요약 ${res.summarizedCount}건, 캐시 ${res.cachedSummaryCount}건)"
                }
                CurationJobType.HACKER_NEWS -> {
                    updateProgress(type, 25, "Hacker News 인기 글을 수집·번역하는 중입니다...", startedAt)
                    val res = hackerNews.collectDaily()
                    "완료: ${res.collectedCount}건 수집 (신규 요약 ${res.summarizedCount}건, 캐시 ${res.cachedSummaryCount}건)"
                }
                CurationJobType.POLICY_NEWS -> {
                    updateProgress(type, 25, "대한민국 정책브리핑 기사를 수집·요약하는 중입니다...", startedAt)
                    val res = policyNews.collectDaily()
                    "완료: ${res.collectedCount}건 수집 (신규 요약 ${res.summarizedCount}건, 캐시 ${res.cachedSummaryCount}건)"
                }
                CurationJobType.ASSEMBLY_BILLS -> {
                    updateProgress(type, 25, "국회 발의 법률안을 수집·요약하는 중입니다...", startedAt)
                    val res = assemblyBills.collectDaily()
                    "완료: ${res.collectedCount}건 수집 (신규 요약 ${res.summarizedCount}건, 캐시 ${res.cachedSummaryCount}건)"
                }
                CurationJobType.TECH_JOBS -> {
                    val res = techJobs.collectDaily { completed, total, companyName ->
                        if (total > 0) {
                            val pct = (5 + (completed * 90) / total).coerceIn(5, 95)
                            val msg = if (completed < total) {
                                "${completed + 1}/$total 기업 수집 중 ($companyName)..."
                            } else {
                                "마감 공고 정리 중..."
                            }
                            updateProgress(type, pct, msg, startedAt)
                        }
                    }
                    "완료: ${res.companiesScanned}개 기업 스캔, 진행 중 ${res.openCount}건 (신규 ${res.newlyAddedCount}건, 마감 ${res.closedCount}건, AI 분석 ${res.analyzedCount}건)"
                }
            }

            states[type] = CurationJobProgress(
                type = type.key,
                label = type.label,
                schedule = type.schedule,
                status = CurationRunStatus.COMPLETED,
                percent = 100,
                message = summaryMessage,
                startedAt = startedAt,
                finishedAt = clock.instant(),
            )
        } catch (ex: Throwable) {
            if (ex is InterruptedException) {
                Thread.currentThread().interrupt()
            }
            log.error("Manual curation collection failed for {}: {}", type.key, ex.message, ex)
            states[type] = CurationJobProgress(
                type = type.key,
                label = type.label,
                schedule = type.schedule,
                status = CurationRunStatus.FAILED,
                percent = 0,
                message = "수집 실패: ${ex.message ?: ex.javaClass.simpleName}",
                startedAt = startedAt,
                finishedAt = clock.instant(),
            )
        }
    }

    private fun updateProgress(
        type: CurationJobType,
        percent: Int,
        message: String,
        startedAt: java.time.Instant,
    ) {
        states[type] = CurationJobProgress(
            type = type.key,
            label = type.label,
            schedule = type.schedule,
            status = CurationRunStatus.RUNNING,
            percent = percent,
            message = message,
            startedAt = startedAt,
            finishedAt = null,
        )
    }

    private fun idleState(type: CurationJobType) = CurationJobProgress(
        type = type.key,
        label = type.label,
        schedule = type.schedule,
        status = CurationRunStatus.IDLE,
        percent = 0,
        message = "대기 중",
    )
}
