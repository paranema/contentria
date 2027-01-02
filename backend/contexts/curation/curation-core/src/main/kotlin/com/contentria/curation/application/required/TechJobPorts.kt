package com.contentria.curation.application.required

import com.contentria.curation.domain.JobCompany
import com.contentria.curation.domain.JobPosting
import org.springframework.data.repository.Repository
import java.time.Instant
import java.util.UUID

interface JobCompanyRepository : Repository<JobCompany, String> {
    fun findAllByIsActiveTrueOrderByNameKoAsc(): List<JobCompany>
    fun saveAll(companies: Iterable<JobCompany>): List<JobCompany>
}

interface JobPostingRepository : Repository<JobPosting, UUID> {
    fun findAllByIsOpenTrueOrderByPublishedAtDescCreatedAtDesc(): List<JobPosting>
    fun findAllByCompanySlug(companySlug: String): List<JobPosting>
    fun saveAll(postings: Iterable<JobPosting>): List<JobPosting>
    fun deleteByIsOpenFalseAndLastSeenAtBefore(cutoff: Instant): Long
}

/** 공개 ATS API(Greenhouse, Ashby, Lever, Greeting 등)에서 특정 기업의 채용 공고 목록 및 JD 본문을 조회하는 포트입니다. */
interface TechJobFetcher {
    fun fetchCompanyJobs(company: JobCompany): List<FetchedTechJob>
    fun fetchJobDescription(applyUrl: String): String = ""
}

/** 금융감독원 Open DART에서 국내 외감·상장 테크 기업의 재무 실적 및 임직원·평균 급여를 조회하는 포트입니다. */
interface CompanyFinancialsFetcher {
    fun fetchAll(companies: List<JobCompany>): Map<String, FetchedCompanyFinancials>

    companion object {
        val NOOP = object : CompanyFinancialsFetcher {
            override fun fetchAll(companies: List<JobCompany>): Map<String, FetchedCompanyFinancials> = emptyMap()
        }
    }
}

data class FetchedCompanyFinancials(
    val corpCode: String,
    val fiscalYear: Int? = null,
    val revenueKrw: Long? = null,
    val prevRevenueKrw: Long? = null,
    val operatingProfitKrw: Long? = null,
    val netIncomeKrw: Long? = null,
    val employeeCount: Int? = null,
    val avgSalaryKrw: Long? = null,
    val auditRceptNo: String? = null,
    val auditReportName: String? = null,
)

/** 채용 공고 JD 본문을 분석해 해결하는 문제·주요 역할·기대 경험·블로그 주제를 추출하는 포트입니다. */
interface TechJobAnalyzer {
    fun analyze(target: TechJobAnalysisTarget): TechJobAnalysisResult?
}

data class TechJobAnalysisTarget(
    val companyName: String,
    val title: String,
    val jobFamily: String,
    val descriptionText: String,
)

data class TechJobAnalysisResult(
    val problemKo: String,
    val roleKo: String? = null,
    val expectations: List<String> = emptyList(),
    val blogTopicKo: String? = null,
    val careerLevel: String? = null,
    val careerLabel: String? = null,
)

data class FetchedTechJob(
    val externalId: String,
    val title: String,
    val department: String,
    val locationRaw: String,
    val applyUrl: String,
    val snippet: String = "",
    val publishedAt: Instant? = null,
    val careerType: String? = null,
    val careerFrom: Int? = null,
    val careerTo: Int? = null,
)
