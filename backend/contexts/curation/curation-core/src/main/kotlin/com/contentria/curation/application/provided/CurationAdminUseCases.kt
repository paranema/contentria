package com.contentria.curation.application.provided

import java.time.Instant

enum class CurationJobType(
    val key: String,
    val label: String,
    val schedule: String,
) {
    GITHUB_TRENDS("github-trends", "GitHub 트렌드", "매일 07:00 KST"),
    HACKER_NEWS("hacker-news", "개발 뉴스", "매일 07:10 KST"),
    POLICY_NEWS("policy-news", "정책 브리핑", "매일 07:20 KST"),
    ASSEMBLY_BILLS("assembly-bills", "국회 법안", "매일 07:30 KST"),
    TECH_JOBS("tech-jobs", "테크 기업 채용", "매일 07:40 KST");

    companion object {
        fun fromKey(key: String): CurationJobType? =
            entries.firstOrNull { it.key.equals(key.trim(), ignoreCase = true) }
    }
}

enum class CurationRunStatus {
    IDLE,
    RUNNING,
    COMPLETED,
    FAILED,
}

data class CurationJobProgress(
    val type: String,
    val label: String,
    val schedule: String,
    val status: CurationRunStatus,
    val percent: Int,
    val message: String,
    val startedAt: Instant? = null,
    val finishedAt: Instant? = null,
)

/** 관리자 콘솔에서 큐레이션 배치를 비동기 수동 실행하고 진행률을 조회하는 유스케이스입니다. */
interface CurationAdminUseCase {
    fun getStatuses(): List<CurationJobProgress>
    fun trigger(typeKey: String): CurationJobProgress
}
