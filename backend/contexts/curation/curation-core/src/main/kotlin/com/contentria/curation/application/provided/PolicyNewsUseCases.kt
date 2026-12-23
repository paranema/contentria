package com.contentria.curation.application.provided

import java.time.Instant
import java.time.LocalDate

/** 대한민국 정책브리핑 일간 정책뉴스 조회 유스케이스입니다. */
interface PolicyNewsQuery {
    fun getDailyPolicyNews(date: LocalDate? = null, category: String? = null, limit: Int = 20): PolicyNewsPage
}

/** 대한민국 정책브리핑 일간 수집·요약 및 30일 보관 정리 유스케이스입니다. */
interface CollectPolicyNewsUseCase {
    fun collectDaily(targetDate: LocalDate? = null): CollectPolicyNewsResult
}

data class PolicyNewsPage(
    val trendDate: LocalDate?,
    val availableDates: List<LocalDate>,
    val categories: List<String>,
    val items: List<PolicyNewsItem>,
)

data class PolicyNewsItem(
    val rank: Int,
    val newsId: String,
    val title: String,
    val ministry: String,
    val articleUrl: String,
    val category: String,
    val summaryKo: String?,
    val tags: List<String>,
    val publishedAt: Instant?,
)

data class CollectPolicyNewsResult(
    val trendDate: LocalDate,
    val collectedCount: Int,
    val summarizedCount: Int,
    val cachedSummaryCount: Int,
    val purgedEntriesCount: Int,
)
