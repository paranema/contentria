package com.contentria.curation.application.provided

import java.time.LocalDate

/** GitHub Trending 일간 순위 조회 유스케이스입니다. */
interface GithubTrendsQuery {
    fun getDailyTrends(date: LocalDate? = null, language: String? = null, limit: Int = 25): GithubTrendsPage
}

/** GitHub Trending 일간 수집·요약 및 30일 보관 정리 유스케이스입니다. */
interface CollectGithubTrendsUseCase {
    fun collectDaily(targetDate: LocalDate? = null): CollectGithubTrendsResult
}

data class GithubTrendsPage(
    val trendDate: LocalDate?,
    val hasPreviousDate: Boolean = false,
    val availableDates: List<LocalDate>,
    val languages: List<String>,
    val items: List<GithubTrendItem>,
)

data class GithubTrendItem(
    val rank: Int,
    val previousRank: Int? = null,
    val repoFullName: String,
    val repoUrl: String,
    val description: String?,
    val language: String?,
    val totalStars: Int,
    val starsToday: Int,
    val forks: Int,
    val summaryKo: String?,
    val backgroundKo: String? = null,
    val problemKo: String? = null,
    val useCases: List<String> = emptyList(),
    val tags: List<String>,
)

data class CollectGithubTrendsResult(
    val trendDate: LocalDate,
    val collectedCount: Int,
    val summarizedCount: Int,
    val cachedSummaryCount: Int,
    val purgedEntriesCount: Int,
)
