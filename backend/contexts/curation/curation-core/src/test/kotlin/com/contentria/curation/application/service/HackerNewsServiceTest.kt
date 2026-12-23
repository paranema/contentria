package com.contentria.curation.application.service

import com.contentria.curation.application.required.ArticleMetaFetcher
import com.contentria.curation.application.required.FetchedHackerNewsStory
import com.contentria.curation.application.required.HackerNewsEntryRepository
import com.contentria.curation.application.required.HackerNewsFetcher
import com.contentria.curation.application.required.HackerNewsSummaryRepository
import com.contentria.curation.application.required.NewsSummarizer
import com.contentria.curation.application.required.NewsSummaryResult
import com.contentria.curation.application.required.NewsSummaryTarget
import com.contentria.curation.domain.HackerNewsEntry
import com.contentria.curation.domain.HackerNewsSummary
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

class HackerNewsServiceTest {

    private val fixedInstant = Instant.parse("2026-12-22T22:10:00Z") // KST 2026-12-23 07:10
    private val clock = Clock.fixed(fixedInstant, ZoneOffset.UTC)

    private val noopTxTemplate = TransactionTemplate(object : PlatformTransactionManager {
        override fun getTransaction(definition: TransactionDefinition?): TransactionStatus = SimpleTransactionStatus()
        override fun commit(status: TransactionStatus) {}
        override fun rollback(status: TransactionStatus) {}
    })

    @Test
    fun `일간 뉴스 수집 시 캐시 재사용, 전일 순위 사전 저장, 30일 초과 정리를 수행한다`() {
        val prevDate = LocalDate.of(2026, 12, 22)
        val entries = mutableListOf(
            HackerNewsEntry(
                trendDate = LocalDate.of(2026, 11, 20), // 33일 전 -> 삭제 대상
                rank = 1,
                hnItemId = 100L,
                titleEn = "Old story",
                titleKo = "오래된 뉴스",
                articleUrl = "https://example.com/old",
                sourceDomain = "example.com",
                hnUrl = "https://news.ycombinator.com/item?id=100",
                score = 100,
                commentCount = 20,
                category = "기타",
                summaryKo = "오래된 요약",
                tags = "기타",
                postedAt = fixedInstant.minusSeconds(86400 * 33L),
                createdAt = fixedInstant.minusSeconds(86400 * 33L),
            ),
            HackerNewsEntry(
                trendDate = prevDate,
                rank = 3,
                hnItemId = 200L,
                titleEn = "Cached story",
                titleKo = "캐시된 뉴스",
                articleUrl = "https://cloudflare.com/post",
                sourceDomain = "cloudflare.com",
                hnUrl = "https://news.ycombinator.com/item?id=200",
                score = 320,
                commentCount = 90,
                category = "인프라",
                summaryKo = "캐시된 요약",
                tags = "인프라,네트워크",
                postedAt = fixedInstant.minusSeconds(86400),
                createdAt = fixedInstant.minusSeconds(86400),
            ),
        )
        val summaries = mutableMapOf(
            200L to HackerNewsSummary(
                hnItemId = 200L,
                titleKo = "캐시된 뉴스 제목",
                summaryKo = "캐시된 한국어 요약",
                category = "인프라",
                tags = "인프라,CDN",
                summarizedAt = fixedInstant.minusSeconds(86400),
            )
        )

        val entryRepo = InMemoryEntryRepository(entries)
        val summaryRepo = InMemorySummaryRepository(summaries)
        var summarizeCalls = 0

        val service = HackerNewsService(
            entryRepository = entryRepo,
            summaryRepository = summaryRepo,
            newsFetcher = object : HackerNewsFetcher {
                override fun fetchTopStories(limit: Int) = listOf(
                    FetchedHackerNewsStory(
                        rank = 1,
                        hnItemId = 200L,
                        titleEn = "Cached story",
                        articleUrl = "https://cloudflare.com/post",
                        sourceDomain = "cloudflare.com",
                        hnUrl = "https://news.ycombinator.com/item?id=200",
                        score = 450,
                        commentCount = 120,
                        postedAt = fixedInstant.minusSeconds(3600),
                    ),
                    FetchedHackerNewsStory(
                        rank = 2,
                        hnItemId = 300L,
                        titleEn = "New AI compiler",
                        articleUrl = "https://ai.example.com/compiler",
                        sourceDomain = "ai.example.com",
                        hnUrl = "https://news.ycombinator.com/item?id=300",
                        score = 280,
                        commentCount = 65,
                        postedAt = fixedInstant.minusSeconds(1800),
                    ),
                )
            },
            articleMetaFetcher = object : ArticleMetaFetcher {
                override fun fetchMetaDescription(articleUrl: String) = "Public meta description"
            },
            summarizer = object : NewsSummarizer {
                override fun summarize(target: NewsSummaryTarget): NewsSummaryResult {
                    summarizeCalls++
                    return NewsSummaryResult(
                        titleKo = "새로운 AI 컴파일러 공개",
                        summaryKo = "신규 AI 컴파일러의 핵심 최적화 기법을 소개합니다.",
                        category = "AI",
                        tags = listOf("AI", "컴파일러"),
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

        val todayPage = service.getDailyNews()
        assertThat(todayPage.trendDate).isEqualTo(LocalDate.of(2026, 12, 23))
        assertThat(todayPage.hasPreviousDate).isTrue()
        assertThat(todayPage.categories).containsExactly("AI", "인프라")
        assertThat(todayPage.items.map { it.hnItemId to it.previousRank }).containsExactly(
            200L to 3,
            300L to null,
        )

        val aiOnly = service.getDailyNews(category = "AI")
        assertThat(aiOnly.items).hasSize(1)
        assertThat(aiOnly.items[0].titleKo).isEqualTo("새로운 AI 컴파일러 공개")
    }

    private class InMemoryEntryRepository(
        private val store: MutableList<HackerNewsEntry>,
    ) : HackerNewsEntryRepository {
        override fun saveAll(entries: Iterable<HackerNewsEntry>): List<HackerNewsEntry> {
            val list = entries.toList()
            store.addAll(list)
            return list
        }

        override fun findByTrendDateOrderByRankAsc(trendDate: LocalDate): List<HackerNewsEntry> =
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
        private val store: MutableMap<Long, HackerNewsSummary>,
    ) : HackerNewsSummaryRepository {
        override fun findByHnItemId(hnItemId: Long): HackerNewsSummary? = store[hnItemId]
        override fun save(summary: HackerNewsSummary): HackerNewsSummary {
            store[summary.hnItemId] = summary
            return summary
        }

        override fun deleteBySummarizedAtBefore(cutoff: Instant): Long {
            val before = store.size
            store.entries.removeIf { it.value.summarizedAt.isBefore(cutoff) }
            return (before - store.size).toLong()
        }
    }
}
