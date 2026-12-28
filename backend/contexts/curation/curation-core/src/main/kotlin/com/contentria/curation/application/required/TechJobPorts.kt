package com.contentria.curation.application.required

import com.contentria.curation.domain.JobCompany
import com.contentria.curation.domain.JobPosting
import org.springframework.data.repository.Repository
import java.time.Instant
import java.util.UUID

interface JobCompanyRepository : Repository<JobCompany, String> {
    fun findAllByIsActiveTrueOrderByNameKoAsc(): List<JobCompany>
}

interface JobPostingRepository : Repository<JobPosting, UUID> {
    fun findAllByIsOpenTrueOrderByPublishedAtDescCreatedAtDesc(): List<JobPosting>
    fun findAllByCompanySlug(companySlug: String): List<JobPosting>
    fun saveAll(postings: Iterable<JobPosting>): List<JobPosting>
    fun deleteByIsOpenFalseAndLastSeenAtBefore(cutoff: Instant): Long
}

/** 공개 ATS API(Greenhouse, Ashby, Lever 등)에서 특정 기업의 채용 공고 목록을 조회하는 포트입니다. */
interface TechJobFetcher {
    fun fetchCompanyJobs(company: JobCompany): List<FetchedTechJob>
}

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
