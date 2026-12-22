package com.contentria.curation.application.service

import com.contentria.curation.application.required.FetchedTrendingRepo
import com.contentria.curation.application.required.GithubReadmeFetcher
import com.contentria.curation.application.required.GithubRepoSummaryRepository
import com.contentria.curation.application.required.GithubTrendingEntryRepository
import com.contentria.curation.application.required.GithubTrendingFetcher
import com.contentria.curation.application.required.RepoSummarizer
import com.contentria.curation.application.required.RepoSummaryResult
import com.contentria.curation.application.required.RepoSummaryTarget
import com.contentria.curation.domain.GithubRepoSummary
import com.contentria.curation.domain.GithubTrendingEntry
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.TransactionStatus
import org.springframework.transaction.support.SimpleTransactionStatus
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class GithubTrendsServiceTest {

    private val fixedInstant = Instant.parse("2026-12-22T22:00:00Z") // KST 2026-12-23 07:00
    private val clock = Clock.fixed(fixedInstant, ZoneOffset.UTC)

    private val noopTxTemplate = TransactionTemplate(object : PlatformTransactionManager {
        override fun getTransaction(definition: TransactionDefinition?): TransactionStatus = SimpleTransactionStatus()
        override fun commit(status: TransactionStatus) {}
        override fun rollback(status: TransactionStatus) {}
    })

    @Test
    fun `일간 트렌딩 수집 시 7일 이내 요약 캐시를 재사용하고 30일 초과 데이터를 정리한다`() {
        val entries = mutableListOf(
            GithubTrendingEntry(
                trendDate = LocalDate.of(2026, 11, 20), // 33일 전 데이터 -> 삭제 대상
                rank = 1,
                repoFullName = "old/repo",
                repoUrl = "https://github.com/old/repo",
                description = "old",
                language = "Go",
                totalStars = 100,
                starsToday = 10,
                forks = 5,
                summaryKo = "오래된 요약",
                tags = "Go",
                createdAt = fixedInstant.minusSeconds(86400 * 33L),
            )
        )
        val summaries = mutableMapOf(
            "cached/repo" to GithubRepoSummary(
                repoFullName = "cached/repo",
                summaryKo = "캐시된 한국어 요약",
                tags = "AI,캐시",
                summarizedAt = fixedInstant.minusSeconds(86400 * 2L),
            )
        )

        val entryRepo = InMemoryEntryRepository(entries)
        val summaryRepo = InMemorySummaryRepository(summaries)
        var summarizeCalls = 0

        val service = GithubTrendsService(
            entryRepository = entryRepo,
            summaryRepository = summaryRepo,
            trendingFetcher = object : GithubTrendingFetcher {
                override fun fetchDailyTrending() = listOf(
                    FetchedTrendingRepo(1, "cached/repo", "https://github.com/cached/repo", "desc1", "Python", 5000, 300, 120),
                    FetchedTrendingRepo(2, "fresh/repo", "https://github.com/fresh/repo", "desc2", "Kotlin", 1200, 200, 40),
                )
            },
            readmeFetcher = object : GithubReadmeFetcher {
                override fun fetchReadmeSnippet(repoFullName: String, maxChars: Int) = "# $repoFullName README"
            },
            summarizer = object : RepoSummarizer {
                override fun summarize(target: RepoSummaryTarget): RepoSummaryResult {
                    summarizeCalls++
                    return RepoSummaryResult("신규 한국어 요약", listOf("Kotlin", "오픈소스"))
                }
            },
            transactions = noopTxTemplate,
            clock = clock,
        )

        val result = service.collectDaily()

        assertThat(result.trendDate).isEqualTo(LocalDate.of(2026, 12, 23))
        assertThat(result.collectedCount).isEqualTo(2)
        assertThat(result.cachedSummaryCount).isEqualTo(1)
        assertThat(result.summarizedCount).isEqualTo(1)
        assertThat(result.purgedEntriesCount).isEqualTo(1)
        assertThat(summarizeCalls).isEqualTo(1)

        val page = service.getDailyTrends(language = "Kotlin")
        assertThat(page.trendDate).isEqualTo(LocalDate.of(2026, 12, 23))
        assertThat(page.languages).containsExactly("Kotlin", "Python")
        assertThat(page.items).hasSize(1)
        assertThat(page.items[0].repoFullName).isEqualTo("fresh/repo")
        assertThat(page.items[0].summaryKo).isEqualTo("신규 한국어 요약")
        assertThat(page.items[0].tags).containsExactly("Kotlin", "오픈소스")
    }

    private class InMemoryEntryRepository(
        private val store: MutableList<GithubTrendingEntry>,
    ) : GithubTrendingEntryRepository {
        override fun saveAll(entries: Iterable<GithubTrendingEntry>): List<GithubTrendingEntry> {
            val list = entries.toList()
            store.addAll(list)
            return list
        }

        override fun findByTrendDateOrderByRankAsc(trendDate: LocalDate): List<GithubTrendingEntry> =
            store.filter { it.trendDate == trendDate }.sortedBy { it.rank }

        override fun findDistinctTrendDatesDesc(): List<LocalDate> =
            store.map { it.trendDate }.distinct().sortedDescending()

        override fun deleteByTrendDate(trendDate: LocalDate): Long {
            val before = store.size
            store.removeIf { it.trendDate == trendDate }
            return (before - store.size).toLong()
        }

        override fun deleteByTrendDateBefore(cutoffDate: LocalDate): Long {
            val before = store.size
            store.removeIf { it.trendDate.isBefore(cutoffDate) }
            return (before - store.size).toLong()
        }
    }

    private class InMemorySummaryRepository(
        private val store: MutableMap<String, GithubRepoSummary>,
    ) : GithubRepoSummaryRepository {
        override fun findByRepoFullName(repoFullName: String): GithubRepoSummary? = store[repoFullName]
        override fun save(summary: GithubRepoSummary): GithubRepoSummary {
            store[summary.repoFullName] = summary
            return summary
        }

        override fun deleteBySummarizedAtBefore(cutoff: Instant): Long {
            val before = store.size
            store.entries.removeIf { it.value.summarizedAt.isBefore(cutoff) }
            return (before - store.size).toLong()
        }
    }
}
