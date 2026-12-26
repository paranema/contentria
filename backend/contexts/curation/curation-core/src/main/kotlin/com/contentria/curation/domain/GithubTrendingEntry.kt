package com.contentria.curation.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.NamedQuery
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/**
 * 특정 날짜(KST 기준)의 GitHub Trending 일간 순위 스냅샷 항목입니다.
 * 30일 이상 지난 스냅샷은 수집 배치에서 자동 정리합니다.
 */
@Entity
@Table(name = "github_trending_entry", schema = CurationSchema.NAME)
@NamedQuery(
    name = "GithubTrendingEntry.findDistinctTrendDatesDesc",
    query = "select distinct e.trendDate from GithubTrendingEntry e order by e.trendDate desc",
)
class GithubTrendingEntry(
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = UUID.randomUUID(),

    @Column(name = "trend_date", nullable = false)
    val trendDate: LocalDate,

    @Column(name = "rank", nullable = false)
    val rank: Short,

    @Column(name = "previous_rank")
    val previousRank: Short? = null,

    @Column(name = "repo_full_name", nullable = false, length = 255)
    val repoFullName: String,

    @Column(name = "repo_url", nullable = false, length = 512)
    val repoUrl: String,

    @Column(name = "description", columnDefinition = "TEXT")
    val description: String?,

    @Column(name = "language", length = 64)
    val language: String?,

    @Column(name = "total_stars", nullable = false)
    val totalStars: Int,

    @Column(name = "stars_today", nullable = false)
    val starsToday: Int,

    @Column(name = "forks", nullable = false)
    val forks: Int,

    @Column(name = "summary_ko", columnDefinition = "TEXT")
    val summaryKo: String?,

    @Column(name = "background_ko", columnDefinition = "TEXT")
    val backgroundKo: String? = null,

    @Column(name = "problem_ko", columnDefinition = "TEXT")
    val problemKo: String? = null,

    @Column(name = "use_cases", nullable = false, columnDefinition = "TEXT")
    val useCases: String = "",

    @Column(name = "tags", nullable = false, columnDefinition = "TEXT")
    val tags: String,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant,
) {
    /** 쉼표로 직렬화된 태그 문자열을 정리된 목록으로 반환합니다. */
    fun tagList(): List<String> =
        tags.split(',').map(String::trim).filter(String::isNotEmpty)

    /** 줄바꿈으로 직렬화된 활용 사례 문자열을 정리된 목록으로 반환합니다. */
    fun useCaseList(): List<String> =
        useCases.split('\n').map(String::trim).filter(String::isNotEmpty)

    companion object {
        fun serializeTags(tags: List<String>): String =
            tags.map(String::trim).filter(String::isNotEmpty).distinct().take(3).joinToString(",")

        fun serializeUseCases(items: List<String>): String =
            items.map(String::trim).filter(String::isNotEmpty).distinct().take(3).joinToString("\n")
    }
}
