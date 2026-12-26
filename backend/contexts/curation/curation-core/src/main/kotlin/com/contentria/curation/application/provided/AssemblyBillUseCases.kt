package com.contentria.curation.application.provided

import java.time.LocalDate

/** 국회 발의 법률안 일간 조회 유스케이스입니다. */
interface AssemblyBillQuery {
    fun getDailyBills(date: LocalDate? = null, category: String? = null, limit: Int = 20): AssemblyBillPage
}

/** 국회 발의 법률안 일간 수집·요약 및 30일 보관 정리 유스케이스입니다. */
interface CollectAssemblyBillsUseCase {
    fun collectDaily(targetDate: LocalDate? = null): CollectAssemblyBillsResult
}

data class AssemblyBillPage(
    val trendDate: LocalDate?,
    val availableDates: List<LocalDate>,
    val categories: List<String>,
    val items: List<AssemblyBillItem>,
)

data class AssemblyBillItem(
    val rank: Int,
    val billId: String,
    val billNo: String,
    val billName: String,
    val easyTitle: String? = null,
    val proposer: String,
    val committee: String,
    val proposeDate: LocalDate?,
    val procResult: String,
    val detailUrl: String,
    val category: String,
    val summaryKo: String?,
    val tags: List<String>,
)

data class CollectAssemblyBillsResult(
    val trendDate: LocalDate,
    val collectedCount: Int,
    val summarizedCount: Int,
    val cachedSummaryCount: Int,
    val purgedEntriesCount: Int,
)
