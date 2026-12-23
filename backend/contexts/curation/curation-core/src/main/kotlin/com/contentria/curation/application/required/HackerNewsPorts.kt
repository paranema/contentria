package com.contentria.curation.application.required

import com.contentria.curation.domain.HackerNewsEntry
import com.contentria.curation.domain.HackerNewsSummary
import org.springframework.data.repository.Repository
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

interface HackerNewsEntryRepository : Repository<HackerNewsEntry, UUID> {
    fun saveAll(entries: Iterable<HackerNewsEntry>): List<HackerNewsEntry>
    fun findByTrendDateOrderByRankAsc(trendDate: LocalDate): List<HackerNewsEntry>
    fun findDistinctTrendDatesDesc(): List<LocalDate>
    fun deleteByTrendDate(trendDate: LocalDate): Long
    fun deleteByTrendDateBefore(cutoffDate: LocalDate): Long
}

interface HackerNewsSummaryRepository : Repository<HackerNewsSummary, Long> {
    fun findByHnItemId(hnItemId: Long): HackerNewsSummary?
    fun save(summary: HackerNewsSummary): HackerNewsSummary
    fun deleteBySummarizedAtBefore(cutoff: Instant): Long
}

/** Hacker News 공식 Firebase API에서 상위 인기 스토리 목록을 수집하는 포트입니다. */
interface HackerNewsFetcher {
    fun fetchTopStories(limit: Int): List<FetchedHackerNewsStory>
}

data class FetchedHackerNewsStory(
    val rank: Int,
    val hnItemId: Long,
    val titleEn: String,
    val articleUrl: String,
    val sourceDomain: String,
    val hnUrl: String,
    val score: Int,
    val commentCount: Int,
    val postedAt: Instant?,
)

/** 외부 기사 URL의 공개 메타 설명(og:description / meta description)만 가볍게 추출하는 포트입니다. */
interface ArticleMetaFetcher {
    fun fetchMetaDescription(articleUrl: String): String?
}

/** 개발 뉴스 항목을 한국어 제목·요약·카테고리·태그로 정리하는 LLM 추상화 포트입니다. */
interface NewsSummarizer {
    fun summarize(target: NewsSummaryTarget): NewsSummaryResult?
}

data class NewsSummaryTarget(
    val titleEn: String,
    val sourceDomain: String,
    val metaDescription: String?,
)

data class NewsSummaryResult(
    val titleKo: String,
    val summaryKo: String,
    val category: String,
    val tags: List<String>,
)
