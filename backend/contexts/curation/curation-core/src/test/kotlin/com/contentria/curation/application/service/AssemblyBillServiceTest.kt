package com.contentria.curation.application.service

import com.contentria.curation.application.required.AssemblyBillEntryRepository
import com.contentria.curation.application.required.AssemblyBillFetcher
import com.contentria.curation.application.required.AssemblyBillReasonFetcher
import com.contentria.curation.application.required.AssemblyBillSummarizer
import com.contentria.curation.application.required.AssemblyBillSummaryRepository
import com.contentria.curation.application.required.AssemblyBillSummaryResult
import com.contentria.curation.application.required.AssemblyBillSummaryTarget
import com.contentria.curation.application.required.FetchedAssemblyBill
import com.contentria.curation.domain.AssemblyBillEntry
import com.contentria.curation.domain.AssemblyBillSummary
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

class AssemblyBillServiceTest {

    private val fixedInstant = Instant.parse("2026-12-25T22:30:00Z") // KST 2026-12-26 07:30
    private val clock = Clock.fixed(fixedInstant, ZoneOffset.UTC)

    private val noopTxTemplate = TransactionTemplate(object : PlatformTransactionManager {
        override fun getTransaction(definition: TransactionDefinition?): TransactionStatus = SimpleTransactionStatus()
        override fun commit(status: TransactionStatus) {}
        override fun rollback(status: TransactionStatus) {}
    })

    @Test
    fun `일간 발의 법률안 수집 시 7일 캐시 재사용과 30일 초과 데이터 정리 및 분야 조회가 동작한다`() {
        val entries = mutableListOf(
            AssemblyBillEntry(
                trendDate = LocalDate.of(2026, 11, 20), // 36일 전 -> 삭제 대상
                rank = 1,
                billId = "PRC_OLD",
                billNo = "2200001",
                billName = "오래된 법률안",
                proposer = "홍OO의원",
                committee = "기획재정위원회",
                proposeDate = LocalDate.of(2026, 11, 19),
                procResult = "계류",
                detailUrl = "https://likms.assembly.go.kr/bill/billDetail.do?billId=PRC_OLD",
                category = "경제",
                summaryKo = "오래된 요약",
                tags = "경제",
                createdAt = fixedInstant.minusSeconds(86400 * 36L),
            )
        )
        val summaries = mutableMapOf(
            "PRC_CACHED" to AssemblyBillSummary(
                billId = "PRC_CACHED",
                summaryKo = "캐시된 법률안 요약",
                category = "경제",
                tags = "세제,기업",
                summarizedAt = fixedInstant.minusSeconds(86400),
            )
        )

        val entryRepo = InMemoryEntryRepository(entries)
        val summaryRepo = InMemorySummaryRepository(summaries)
        var summarizeCalls = 0

        val service = AssemblyBillService(
            entryRepository = entryRepo,
            summaryRepository = summaryRepo,
            billFetcher = object : AssemblyBillFetcher {
                override fun fetchRecentBills(limit: Int) = listOf(
                    FetchedAssemblyBill(
                        billId = "PRC_CACHED",
                        billNo = "2200201",
                        billName = "조세특례제한법 일부개정법률안",
                        proposer = "김OO의원 등 12인",
                        committee = "기획재정위원회",
                        proposeDate = LocalDate.of(2026, 12, 25),
                        procResult = "계류",
                        detailUrl = "https://likms.assembly.go.kr/bill/billDetail.do?billId=PRC_CACHED",
                    ),
                    FetchedAssemblyBill(
                        billId = "PRC_FRESH",
                        billNo = "2200202",
                        billName = "인공지능 기본법 일부개정법률안",
                        proposer = "이OO의원 등 14인",
                        committee = "과학기술정보방송통신위원회",
                        proposeDate = LocalDate.of(2026, 12, 26),
                        procResult = "위원회심사",
                        detailUrl = "https://likms.assembly.go.kr/bill/billDetail.do?billId=PRC_FRESH",
                    ),
                )
            },
            reasonFetcher = object : AssemblyBillReasonFetcher {
                override fun fetchReasonSnippet(detailUrl: String) = "제안이유 및 주요내용 샘플"
            },
            summarizer = object : AssemblyBillSummarizer {
                override fun summarize(target: AssemblyBillSummaryTarget): AssemblyBillSummaryResult {
                    summarizeCalls++
                    return AssemblyBillSummaryResult(
                        easyTitle = "고위험 AI 안전성 검증 기준·사업자 의무 명확화",
                        summaryKo = "고위험 AI 서비스의 안전성 검증 기준과 사업자 의무를 명확히 하는 개정안입니다.",
                        category = "IT",
                        tags = listOf("AI기본법", "안전성"),
                    )
                }
            },
            transactions = noopTxTemplate,
            clock = clock,
        )

        val result = service.collectDaily()

        assertThat(result.trendDate).isEqualTo(LocalDate.of(2026, 12, 26))
        assertThat(result.collectedCount).isEqualTo(2)
        assertThat(result.cachedSummaryCount).isEqualTo(1)
        assertThat(result.summarizedCount).isEqualTo(1)
        assertThat(result.purgedEntriesCount).isEqualTo(1)
        assertThat(summarizeCalls).isEqualTo(1)

        val page = service.getDailyBills(category = "IT")
        assertThat(page.trendDate).isEqualTo(LocalDate.of(2026, 12, 26))
        assertThat(page.categories).containsExactly("경제", "IT")
        assertThat(page.items).hasSize(1)
        assertThat(page.items[0].billNo).isEqualTo("2200202")
        assertThat(page.items[0].easyTitle).isEqualTo("고위험 AI 안전성 검증 기준·사업자 의무 명확화")
        assertThat(page.items[0].summaryKo).contains("고위험 AI")
    }

    private class InMemoryEntryRepository(
        private val store: MutableList<AssemblyBillEntry>,
    ) : AssemblyBillEntryRepository {
        override fun saveAll(entries: Iterable<AssemblyBillEntry>): List<AssemblyBillEntry> {
            val list = entries.toList()
            store.addAll(list)
            return list
        }

        override fun findByTrendDateOrderByRankAsc(trendDate: LocalDate): List<AssemblyBillEntry> =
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
        private val store: MutableMap<String, AssemblyBillSummary>,
    ) : AssemblyBillSummaryRepository {
        override fun findByBillId(billId: String): AssemblyBillSummary? = store[billId]
        override fun save(summary: AssemblyBillSummary): AssemblyBillSummary {
            store[summary.billId] = summary
            return summary
        }

        override fun deleteBySummarizedAtBefore(cutoff: Instant): Long {
            val before = store.size
            store.entries.removeIf { it.value.summarizedAt.isBefore(cutoff) }
            return (before - store.size).toLong()
        }
    }
}
