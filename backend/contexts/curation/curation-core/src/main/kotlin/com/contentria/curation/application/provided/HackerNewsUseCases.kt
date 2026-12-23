package com.contentria.curation.application.provided

import java.time.Instant
import java.time.LocalDate

/** Hacker News 일간 개발 뉴스 조회 유스케이스입니다. */
interface HackerNewsQuery {
    fun getDailyNews(date: LocalDate? = null, category: String? = null, limit: Int = 20): HackerNewsPage
}

/** Hacker News 일간 수집·요약 및 30일 보관 정리 유스케이스입니다. */
interface CollectHackerNewsUseCase {
    fun collectDaily(targetDate: LocalDate? = null): CollectHackerNewsResult
}

data class HackerNewsPage(
    val trendDate: LocalDate?,
    val hasPreviousDate: Boolean = false,
    val availableDates: List<LocalDate>,
    val categories: List<String>,
    val items: List<HackerNewsItem>,
)

data class HackerNewsItem(
    val rank: Int,
    val previousRank: Int? = null,
    val hnItemId: Long,
    val titleEn: String,
    val titleKo: String?,
    val articleUrl: String,
    val sourceDomain: String,
    val hnUrl: String,
    val score: Int,
    val commentCount: Int,
    val category: String,
    val summaryKo: String?,
    val tags: List<String>,
    val postedAt: Instant?,
)

data class CollectHackerNewsResult(
    val trendDate: LocalDate,
    val collectedCount: Int,
    val summarizedCount: Int,
    val cachedSummaryCount: Int,
    val purgedEntriesCount: Int,
)
