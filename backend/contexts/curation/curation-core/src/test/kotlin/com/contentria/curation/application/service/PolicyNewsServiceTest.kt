package com.contentria.curation.application.service

import com.contentria.curation.application.required.FetchedPolicyNews
import com.contentria.curation.application.required.PolicyNewsEntryRepository
import com.contentria.curation.application.required.PolicyNewsFetcher
import com.contentria.curation.application.required.PolicyNewsSummarizer
import com.contentria.curation.application.required.PolicyNewsSummaryRepository
import com.contentria.curation.application.required.PolicyNewsSummaryResult
import com.contentria.curation.application.required.PolicyNewsSummaryTarget
import com.contentria.curation.domain.PolicyNewsEntry
import com.contentria.curation.domain.PolicyNewsSummary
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

class PolicyNewsServiceTest {

    private val fixedInstant = Instant.parse("2026-12-22T22:20:00Z") // KST 2026-12-23 07:20
    private val clock = Clock.fixed(fixedInstant, ZoneOffset.UTC)

    private val noopTxTemplate = TransactionTemplate(object : PlatformTransactionManager {
        override fun getTransaction(definition: TransactionDefinition?): TransactionStatus = SimpleTransactionStatus()
        override fun commit(status: TransactionStatus) {}
        override fun rollback(status: TransactionStatus) {}
    })

    @Test
    fun `일간 정책뉴스 수집 시 7일 캐시 재사용과 30일 초과 데이터 정리 및 카테고리 조회가 동작한다`() {
        val entries = mutableListOf(
            PolicyNewsEntry(
                trendDate = LocalDate.of(2026, 11, 20), // 33일 전 -> 삭제 대상
                rank = 1,
                newsId = "old-1",
                title = "오래된 정책",
                ministry = "기획재정부",
                articleUrl = "https://www.korea.kr/news/policyNewsView.do?newsId=old-1",
                category = "경제·금융",
                summaryKo = "오래된 요약",
                tags = "경제",
                publishedAt = fixedInstant.minusSeconds(86400 * 33L),
                createdAt = fixedInstant.minusSeconds(86400 * 33L),
            )
        )
        val summaries = mutableMapOf(
            "cached-1" to PolicyNewsSummary(
                newsId = "cached-1",
                summaryKo = "캐시된 정책 요약",
                category = "경제·금융",
                tags = "금융,세제",
                summarizedAt = fixedInstant.minusSeconds(86400),
            )
        )

        val entryRepo = InMemoryEntryRepository(entries)
        val summaryRepo = InMemorySummaryRepository(summaries)
        var summarizeCalls = 0

        val service = PolicyNewsService(
            entryRepository = entryRepo,
            summaryRepository = summaryRepo,
            policyNewsFetcher = object : PolicyNewsFetcher {
                override fun fetchRecentPolicyNews(startDate: LocalDate, endDate: LocalDate, limit: Int) = listOf(
                    FetchedPolicyNews(
                        newsId = "cached-1",
                        title = "세제 지원 개편",
                        ministry = "기획재정부",
                        articleUrl = "https://www.korea.kr/news/policyNewsView.do?newsId=cached-1",
                        contentSnippet = "내용",
                        publishedAt = fixedInstant.minusSeconds(3600),
                    ),
                    FetchedPolicyNews(
                        newsId = "fresh-2",
                        title = "AI 반도체 연구개발 투자",
                        ministry = "과학기술정보통신부",
                        articleUrl = "https://www.korea.kr/news/policyNewsView.do?newsId=fresh-2",
                        contentSnippet = "과기정통부 발표 내용",
                        publishedAt = fixedInstant.minusSeconds(1800),
                    ),
                )
            },
            summarizer = object : PolicyNewsSummarizer {
                override fun summarize(target: PolicyNewsSummaryTarget): PolicyNewsSummaryResult {
                    summarizeCalls++
                    return PolicyNewsSummaryResult(
                        summaryKo = "과기정통부가 AI 반도체 연구개발 예산을 확대합니다.",
                        category = "과학·IT",
                        tags = listOf("AI반도체", "R&D"),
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

        val page = service.getDailyPolicyNews(category = "과학·IT")
        assertThat(page.trendDate).isEqualTo(LocalDate.of(2026, 12, 23))
        assertThat(page.categories).containsExactly("경제·금융", "과학·IT")
        assertThat(page.items).hasSize(1)
        assertThat(page.items[0].ministry).isEqualTo("과학기술정보통신부")
        assertThat(page.items[0].summaryKo).contains("AI 반도체")
    }

    private class InMemoryEntryRepository(
        private val store: MutableList<PolicyNewsEntry>,
    ) : PolicyNewsEntryRepository {
        override fun saveAll(entries: Iterable<PolicyNewsEntry>): List<PolicyNewsEntry> {
            val list = entries.toList()
            store.addAll(list)
            return list
        }

        override fun findByTrendDateOrderByRankAsc(trendDate: LocalDate): List<PolicyNewsEntry> =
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
        private val store: MutableMap<String, PolicyNewsSummary>,
    ) : PolicyNewsSummaryRepository {
        override fun findByNewsId(newsId: String): PolicyNewsSummary? = store[newsId]
        override fun save(summary: PolicyNewsSummary): PolicyNewsSummary {
            store[summary.newsId] = summary
            return summary
        }

        override fun deleteBySummarizedAtBefore(cutoff: Instant): Long {
            val before = store.size
            store.entries.removeIf { it.value.summarizedAt.isBefore(cutoff) }
            return (before - store.size).toLong()
        }
    }
}
