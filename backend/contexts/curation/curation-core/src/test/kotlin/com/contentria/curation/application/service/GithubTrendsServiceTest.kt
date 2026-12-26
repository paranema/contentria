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
                    return RepoSummaryResult(
                        summaryKo = "신규 한국어 요약",
                        backgroundKo = "빌드 설정이 복잡해진 최신 백엔드 생태계에서 등장했습니다.",
                        problemKo = "반복적인 보일러플레이트 설정과 수동 파이프라인 구성을 자동화합니다.",
                        useCases = listOf("멀티 모듈 CI 파이프라인 구축", "모노레포 빌드 캐시 적용"),
                        tags = listOf("Kotlin", "오픈소스"),
                    )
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
        assertThat(page.hasPreviousDate).isFalse()
        assertThat(page.languages).containsExactly("Kotlin", "Python")
        assertThat(page.items).hasSize(1)
        assertThat(page.items[0].repoFullName).isEqualTo("fresh/repo")
        assertThat(page.items[0].previousRank).isNull()
        assertThat(page.items[0].summaryKo).isEqualTo("신규 한국어 요약")
        assertThat(page.items[0].backgroundKo).contains("백엔드 생태계")
        assertThat(page.items[0].problemKo).contains("보일러플레이트")
        assertThat(page.items[0].useCases).containsExactly("멀티 모듈 CI 파이프라인 구축", "모노레포 빌드 캐시 적용")
        assertThat(page.items[0].tags).containsExactly("Kotlin", "오픈소스")
    }

    @Test
    fun `직전 수집일이 있으면 수집 시점에 previousRank를 미리 계산해 저장하고 hasPreviousDate를 반환한다`() {
        val prevDate = LocalDate.of(2026, 12, 22)
        val entries = mutableListOf(
            GithubTrendingEntry(
                trendDate = prevDate,
                rank = 1,
                repoFullName = "stay/first",
                repoUrl = "https://github.com/stay/first",
                description = "stay",
                language = "Kotlin",
                totalStars = 1000,
                starsToday = 100,
                forks = 10,
                summaryKo = "유지 요약",
                tags = "Kotlin",
                createdAt = fixedInstant.minusSeconds(86400),
            ),
            GithubTrendingEntry(
                trendDate = prevDate,
                rank = 4,
                repoFullName = "rise/up",
                repoUrl = "https://github.com/rise/up",
                description = "rise",
                language = "Python",
                totalStars = 2000,
                starsToday = 200,
                forks = 20,
                summaryKo = "상승 요약",
                tags = "Python",
                createdAt = fixedInstant.minusSeconds(86400),
            ),
            GithubTrendingEntry(
                trendDate = prevDate,
                rank = 2,
                repoFullName = "drop/down",
                repoUrl = "https://github.com/drop/down",
                description = "drop",
                language = "Rust",
                totalStars = 3000,
                starsToday = 50,
                forks = 30,
                summaryKo = "하락 요약",
                tags = "Rust",
                createdAt = fixedInstant.minusSeconds(86400),
            ),
        )

        val entryRepo = InMemoryEntryRepository(entries)
        val summaryRepo = InMemorySummaryRepository(mutableMapOf())

        val service = GithubTrendsService(
            entryRepository = entryRepo,
            summaryRepository = summaryRepo,
            trendingFetcher = object : GithubTrendingFetcher {
                override fun fetchDailyTrending() = listOf(
                    FetchedTrendingRepo(1, "stay/first", "https://github.com/stay/first", "stay", "Kotlin", 1100, 100, 11),
                    FetchedTrendingRepo(2, "rise/up", "https://github.com/rise/up", "rise", "Python", 2500, 500, 25),
                    FetchedTrendingRepo(3, "brand/new", "https://github.com/brand/new", "new", "Go", 500, 400, 5),
                    FetchedTrendingRepo(4, "drop/down", "https://github.com/drop/down", "drop", "Rust", 3050, 50, 31),
                )
            },
            readmeFetcher = object : GithubReadmeFetcher {
                override fun fetchReadmeSnippet(repoFullName: String, maxChars: Int) = null
            },
            summarizer = object : RepoSummarizer {
                override fun summarize(target: RepoSummaryTarget): RepoSummaryResult? = null
            },
            transactions = noopTxTemplate,
            clock = clock,
        )

        service.collectDaily(targetDate = LocalDate.of(2026, 12, 23))

        val todayPage = service.getDailyTrends(date = LocalDate.of(2026, 12, 23))
        assertThat(todayPage.hasPreviousDate).isTrue()
        assertThat(todayPage.items.map { it.repoFullName to it.previousRank }).containsExactly(
            "stay/first" to 1,
            "rise/up" to 4,
            "brand/new" to null,
            "drop/down" to 2,
        )

        val firstDayPage = service.getDailyTrends(date = prevDate)
        assertThat(firstDayPage.hasPreviousDate).isFalse()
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
