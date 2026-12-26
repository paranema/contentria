package com.contentria.curation.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

/**
 * 연속으로 트렌딩에 오르는 저장소의 LLM 재호출을 줄이기 위한 한국어 요약 캐시입니다.
 */
@Entity
@Table(name = "github_repo_summary", schema = CurationSchema.NAME)
class GithubRepoSummary(
    @Id
    @Column(name = "repo_full_name", nullable = false, length = 255)
    val repoFullName: String,

    @Column(name = "summary_ko", nullable = false, columnDefinition = "TEXT")
    var summaryKo: String,

    @Column(name = "background_ko", columnDefinition = "TEXT")
    var backgroundKo: String? = null,

    @Column(name = "problem_ko", columnDefinition = "TEXT")
    var problemKo: String? = null,

    @Column(name = "use_cases", nullable = false, columnDefinition = "TEXT")
    var useCases: String = "",

    @Column(name = "tags", nullable = false, columnDefinition = "TEXT")
    var tags: String,

    @Column(name = "summarized_at", nullable = false)
    var summarizedAt: Instant,
) {
    fun tagList(): List<String> =
        tags.split(',').map(String::trim).filter(String::isNotEmpty)

    fun useCaseList(): List<String> =
        useCases.split('\n').map(String::trim).filter(String::isNotEmpty)

    fun refresh(
        summaryKo: String,
        backgroundKo: String?,
        problemKo: String?,
        useCases: List<String>,
        tags: List<String>,
        now: Instant,
    ) {
        this.summaryKo = summaryKo
        this.backgroundKo = backgroundKo?.trim()?.takeIf(String::isNotEmpty)
        this.problemKo = problemKo?.trim()?.takeIf(String::isNotEmpty)
        this.useCases = GithubTrendingEntry.serializeUseCases(useCases)
        this.tags = GithubTrendingEntry.serializeTags(tags)
        this.summarizedAt = now
    }
}
