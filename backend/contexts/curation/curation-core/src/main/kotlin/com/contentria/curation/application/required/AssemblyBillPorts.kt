package com.contentria.curation.application.required

import com.contentria.curation.domain.AssemblyBillEntry
import com.contentria.curation.domain.AssemblyBillSummary
import org.springframework.data.repository.Repository
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

interface AssemblyBillEntryRepository : Repository<AssemblyBillEntry, UUID> {
    fun saveAll(entries: Iterable<AssemblyBillEntry>): List<AssemblyBillEntry>
    fun findByTrendDateOrderByRankAsc(trendDate: LocalDate): List<AssemblyBillEntry>
    fun findDistinctTrendDatesDesc(): List<LocalDate>
    fun deleteByTrendDate(trendDate: LocalDate): Long
    fun deleteByTrendDateBefore(cutoffDate: LocalDate): Long
}

interface AssemblyBillSummaryRepository : Repository<AssemblyBillSummary, String> {
    fun findByBillId(billId: String): AssemblyBillSummary?
    fun save(summary: AssemblyBillSummary): AssemblyBillSummary
    fun deleteBySummarizedAtBefore(cutoff: Instant): Long
}

/** 열린국회정보 Open API에서 최신 발의 법률안 목록을 조회하는 포트입니다. */
interface AssemblyBillFetcher {
    fun fetchRecentBills(limit: Int): List<FetchedAssemblyBill>
}

data class FetchedAssemblyBill(
    val billId: String,
    val billNo: String,
    val billName: String,
    val proposer: String,
    val committee: String,
    val proposeDate: LocalDate?,
    val procResult: String,
    val detailUrl: String,
)

/** 의안정보시스템 상세 페이지에서 `제안이유 및 주요내용` 텍스트를 보조 발췌하는 포트입니다. */
interface AssemblyBillReasonFetcher {
    fun fetchReasonSnippet(detailUrl: String): String?
}

/** 발의 법률안을 일반 국민이 이해하기 쉬운 중립적 2~3줄 요약과 분야 카테고리로 정리하는 LLM 포트입니다. */
interface AssemblyBillSummarizer {
    fun summarize(target: AssemblyBillSummaryTarget): AssemblyBillSummaryResult?
}

data class AssemblyBillSummaryTarget(
    val billName: String,
    val proposer: String,
    val committee: String,
    val reasonSnippet: String?,
)

data class AssemblyBillSummaryResult(
    val easyTitle: String? = null,
    val summaryKo: String,
    val category: String,
    val tags: List<String>,
)
