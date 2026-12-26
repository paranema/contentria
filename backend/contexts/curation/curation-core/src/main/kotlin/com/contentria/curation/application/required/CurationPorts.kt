package com.contentria.curation.application.required

import com.contentria.curation.domain.GithubRepoSummary
import com.contentria.curation.domain.GithubTrendingEntry
import org.springframework.data.repository.Repository
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

interface GithubTrendingEntryRepository : Repository<GithubTrendingEntry, UUID> {
    fun saveAll(entries: Iterable<GithubTrendingEntry>): List<GithubTrendingEntry>

    fun findByTrendDateOrderByRankAsc(trendDate: LocalDate): List<GithubTrendingEntry>

    fun findDistinctTrendDatesDesc(): List<LocalDate>

    fun deleteByTrendDate(trendDate: LocalDate): Long

    fun deleteByTrendDateBefore(cutoffDate: LocalDate): Long
}

interface GithubRepoSummaryRepository : Repository<GithubRepoSummary, String> {
    fun findByRepoFullName(repoFullName: String): GithubRepoSummary?

    fun save(summary: GithubRepoSummary): GithubRepoSummary

    fun deleteBySummarizedAtBefore(cutoff: Instant): Long
}

/** GitHub Trending 일간 순위 원본 데이터를 가져오는 출력 포트입니다. */
interface GithubTrendingFetcher {
    fun fetchDailyTrending(): List<FetchedTrendingRepo>
}

data class FetchedTrendingRepo(
    val rank: Int,
    val repoFullName: String,
    val repoUrl: String,
    val description: String?,
    val language: String?,
    val totalStars: Int,
    val starsToday: Int,
    val forks: Int,
)

/** 저장소의 README 앞부분 본문을 가져오는 출력 포트입니다. */
interface GithubReadmeFetcher {
    fun fetchReadmeSnippet(repoFullName: String, maxChars: Int): String?
}

/**
 * 저장소 정보를 한국어 요약과 핵심 태그로 변환하는 LLM 출력 포트입니다.
 * OpenAI 외 Gemini·Claude 등으로 교체할 때 이 포트의 어댑터만 교체합니다.
 */
interface RepoSummarizer {
    fun summarize(target: RepoSummaryTarget): RepoSummaryResult?
}

data class RepoSummaryTarget(
    val repoFullName: String,
    val description: String?,
    val language: String?,
    val readmeSnippet: String?,
)

data class RepoSummaryResult(
    val summaryKo: String,
    val backgroundKo: String? = null,
    val problemKo: String? = null,
    val useCases: List<String> = emptyList(),
    val tags: List<String>,
)
