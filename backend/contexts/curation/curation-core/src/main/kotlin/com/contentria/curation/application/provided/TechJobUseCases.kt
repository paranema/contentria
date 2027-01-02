package com.contentria.curation.application.provided

import java.time.Instant

/** 테크 기업 엔지니어링 채용 공고 조회 유스케이스입니다. */
interface TechJobQuery {
    fun getOpenJobs(
        region: String? = null,
        family: String? = null,
        company: String? = null,
        tech: String? = null,
        query: String? = null,
        limit: Int = 60,
    ): TechJobsPage
}

/** 테크 기업 채용 공고 일간 수집 및 마감 동기화 유스케이스입니다. */
interface CollectTechJobsUseCase {
    fun collectDaily(
        onProgress: ((completedCompanies: Int, totalCompanies: Int, companyName: String) -> Unit)? = null,
    ): CollectTechJobsResult
}

data class TechJobsPage(
    val totalOpenCount: Int,
    val lastUpdatedAt: Instant?,
    val regions: List<String>,
    val families: List<String>,
    val topTechTags: List<TechTagCount>,
    val companies: List<JobCompanySummary>,
    val items: List<TechJobItem>,
)

data class TechTagCount(
    val tag: String,
    val count: Int,
)

data class CompanyFinancialsSummary(
    val fiscalYear: Int? = null,
    val revenueKrw: Long? = null,
    val revenueGrowthPct: Double? = null,
    val operatingProfitKrw: Long? = null,
    val netIncomeKrw: Long? = null,
    val employeeCount: Int? = null,
    val avgSalaryKrw: Long? = null,
    val auditReportUrl: String? = null,
    val auditReportName: String? = null,
)

data class JobCompanySummary(
    val slug: String,
    val nameKo: String,
    val nameEn: String,
    val officeRegion: String,
    val officeAddress: String,
    val latitude: Double,
    val longitude: Double,
    val careersUrl: String,
    val openCount: Int,
    val financials: CompanyFinancialsSummary? = null,
)

data class TechJobItem(
    val id: String,
    val companySlug: String,
    val companyNameKo: String,
    val companyNameEn: String,
    val officeRegion: String,
    val officeAddress: String,
    val latitude: Double,
    val longitude: Double,
    val title: String,
    val department: String,
    val jobFamily: String,
    val careerLevel: String = "",
    val careerLabel: String = "",
    val locationRaw: String,
    val applyUrl: String,
    val techTags: List<String>,
    val problemKo: String? = null,
    val roleKo: String? = null,
    val expectations: List<String> = emptyList(),
    val blogTopicKo: String? = null,
    val publishedAt: Instant?,
)

data class CollectTechJobsResult(
    val companiesScanned: Int,
    val openCount: Int,
    val newlyAddedCount: Int,
    val closedCount: Int,
    val analyzedCount: Int = 0,
)
