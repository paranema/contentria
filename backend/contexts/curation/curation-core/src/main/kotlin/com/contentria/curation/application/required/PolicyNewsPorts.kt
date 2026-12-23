package com.contentria.curation.application.required

import com.contentria.curation.domain.PolicyNewsEntry
import com.contentria.curation.domain.PolicyNewsSummary
import org.springframework.data.repository.Repository
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

interface PolicyNewsEntryRepository : Repository<PolicyNewsEntry, UUID> {
    fun saveAll(entries: Iterable<PolicyNewsEntry>): List<PolicyNewsEntry>
    fun findByTrendDateOrderByRankAsc(trendDate: LocalDate): List<PolicyNewsEntry>
    fun findDistinctTrendDatesDesc(): List<LocalDate>
    fun deleteByTrendDate(trendDate: LocalDate): Long
    fun deleteByTrendDateBefore(cutoffDate: LocalDate): Long
}

interface PolicyNewsSummaryRepository : Repository<PolicyNewsSummary, String> {
    fun findByNewsId(newsId: String): PolicyNewsSummary?
    fun save(summary: PolicyNewsSummary): PolicyNewsSummary
    fun deleteBySummarizedAtBefore(cutoff: Instant): Long
}

/** 공공데이터포털 대한민국 정책브리핑 정책뉴스 API에서 일간 정책 기사를 수집하는 포트입니다. */
interface PolicyNewsFetcher {
    fun fetchRecentPolicyNews(startDate: LocalDate, endDate: LocalDate, limit: Int): List<FetchedPolicyNews>
}

data class FetchedPolicyNews(
    val newsId: String,
    val title: String,
    val ministry: String,
    val articleUrl: String,
    val contentSnippet: String?,
    val publishedAt: Instant?,
)

/** 정책뉴스 원문 발췌를 일반인이 이해하기 쉬운 2~3줄 객관 요약과 분야 카테고리로 정리하는 LLM 포트입니다. */
interface PolicyNewsSummarizer {
    fun summarize(target: PolicyNewsSummaryTarget): PolicyNewsSummaryResult?
}

data class PolicyNewsSummaryTarget(
    val title: String,
    val ministry: String,
    val contentSnippet: String?,
)

data class PolicyNewsSummaryResult(
    val summaryKo: String,
    val category: String,
    val tags: List<String>,
)
