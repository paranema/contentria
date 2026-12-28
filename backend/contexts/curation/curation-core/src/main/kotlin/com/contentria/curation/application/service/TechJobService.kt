package com.contentria.curation.application.service

import com.contentria.curation.application.provided.CollectTechJobsResult
import com.contentria.curation.application.provided.CollectTechJobsUseCase
import com.contentria.curation.application.provided.JobCompanySummary
import com.contentria.curation.application.provided.TechJobItem
import com.contentria.curation.application.provided.TechJobQuery
import com.contentria.curation.application.provided.TechJobsPage
import com.contentria.curation.application.provided.TechTagCount
import com.contentria.curation.application.required.JobCompanyRepository
import com.contentria.curation.application.required.JobPostingRepository
import com.contentria.curation.application.required.TechJobAnalysisTarget
import com.contentria.curation.application.required.TechJobAnalyzer
import com.contentria.curation.application.required.TechJobFetcher
import com.contentria.curation.domain.JobClassifier
import com.contentria.curation.domain.JobPosting
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.temporal.ChronoUnit

@Service
class TechJobService(
    private val companyRepository: JobCompanyRepository,
    private val postingRepository: JobPostingRepository,
    private val jobFetcher: TechJobFetcher,
    private val jobAnalyzer: TechJobAnalyzer,
    private val transactions: TransactionTemplate,
    private val clock: Clock,
) : TechJobQuery, CollectTechJobsUseCase {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun getOpenJobs(
        region: String?,
        family: String?,
        company: String?,
        tech: String?,
        query: String?,
        limit: Int,
    ): TechJobsPage {
        val companiesBySlug = companyRepository.findAllByIsActiveTrueOrderByNameKoAsc()
            .associateBy { it.slug }
        val openPostings = postingRepository.findAllByIsOpenTrueOrderByPublishedAtDescCreatedAtDesc()
            .filter { it.companySlug in companiesBySlug }

        if (openPostings.isEmpty()) {
            return TechJobsPage(
                totalOpenCount = 0,
                lastUpdatedAt = null,
                regions = emptyList(),
                families = emptyList(),
                topTechTags = emptyList(),
                companies = emptyList(),
                items = emptyList(),
            )
        }

        val lastUpdatedAt = openPostings.maxOfOrNull { it.lastSeenAt }
        val countByCompany = openPostings.groupingBy { it.companySlug }.eachCount()

        val companies = companiesBySlug.values
            .mapNotNull { comp ->
                val count = countByCompany[comp.slug] ?: 0
                if (count == 0) return@mapNotNull null
                JobCompanySummary(
                    slug = comp.slug,
                    nameKo = comp.nameKo,
                    nameEn = comp.nameEn,
                    officeRegion = comp.officeRegion,
                    officeAddress = comp.officeAddress,
                    latitude = comp.latitude,
                    longitude = comp.longitude,
                    careersUrl = comp.careersUrl,
                    openCount = count,
                )
            }
            .sortedByDescending { it.openCount }

        val regions = companies
            .groupBy { it.officeRegion }
            .entries
            .sortedByDescending { (_, list) -> list.sumOf { it.openCount } }
            .map { it.key }

        val presentFamilies = openPostings.map { it.jobFamily }.toSet()
        val families = JobPosting.ALLOWED_FAMILIES.filter { it in presentFamilies }

        val topTechTags = openPostings
            .flatMap { it.techTagList() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(TOP_TECH_LIMIT)
            .map { TechTagCount(tag = it.key, count = it.value) }

        val normalizedRegion = region?.trim()?.takeIf(String::isNotEmpty)
        val normalizedFamily = family?.trim()?.takeIf(String::isNotEmpty)
        val normalizedCompany = company?.trim()?.takeIf(String::isNotEmpty)
        val normalizedTech = tech?.trim()?.takeIf(String::isNotEmpty)
        val normalizedQuery = query?.trim()?.lowercase()?.takeIf(String::isNotEmpty)
        val clampedLimit = limit.coerceIn(1, MAX_LIMIT)

        val filtered = openPostings.filter { posting ->
            val comp = companiesBySlug[posting.companySlug] ?: return@filter false
            val matchesRegion = normalizedRegion == null || comp.officeRegion.equals(normalizedRegion, ignoreCase = true)
            val matchesFamily = normalizedFamily == null || posting.jobFamily.equals(normalizedFamily, ignoreCase = true)
            val matchesCompany = normalizedCompany == null || comp.slug.equals(normalizedCompany, ignoreCase = true)
            val matchesTech = normalizedTech == null || posting.techTagList().any { it.equals(normalizedTech, ignoreCase = true) }
            val matchesQuery = normalizedQuery == null ||
                posting.title.lowercase().contains(normalizedQuery) ||
                comp.nameKo.lowercase().contains(normalizedQuery) ||
                comp.nameEn.lowercase().contains(normalizedQuery) ||
                posting.department.lowercase().contains(normalizedQuery)
            matchesRegion && matchesFamily && matchesCompany && matchesTech && matchesQuery
        }

        val items = filtered.take(clampedLimit).map { posting ->
            val comp = companiesBySlug.getValue(posting.companySlug)
            TechJobItem(
                id = posting.id.toString(),
                companySlug = comp.slug,
                companyNameKo = comp.nameKo,
                companyNameEn = comp.nameEn,
                officeRegion = comp.officeRegion,
                officeAddress = comp.officeAddress,
                latitude = comp.latitude,
                longitude = comp.longitude,
                title = posting.title,
                department = posting.department,
                jobFamily = posting.jobFamily,
                careerLevel = posting.careerLevel,
                careerLabel = posting.careerLabel,
                locationRaw = posting.locationRaw,
                applyUrl = posting.applyUrl,
                techTags = posting.techTagList(),
                problemKo = posting.problemKo,
                roleKo = posting.roleKo,
                expectations = posting.expectationList(),
                blogTopicKo = posting.blogTopicKo,
                publishedAt = posting.publishedAt,
            )
        }

        return TechJobsPage(
            totalOpenCount = filtered.size,
            lastUpdatedAt = lastUpdatedAt,
            regions = regions,
            families = families,
            topTechTags = topTechTags,
            companies = companies,
            items = items,
        )
    }

    override fun collectDaily(
        onProgress: ((completedCompanies: Int, totalCompanies: Int, companyName: String) -> Unit)?,
    ): CollectTechJobsResult {
        val now = clock.instant()
        val activeCompanies = companyRepository.findAllByIsActiveTrueOrderByNameKoAsc()

        var totalOpen = 0
        var newlyAdded = 0
        var closedCount = 0
        var analyzedCount = 0

        for ((index, company) in activeCompanies.withIndex()) {
            onProgress?.invoke(index, activeCompanies.size, company.nameKo)
            val rawJobs = jobFetcher.fetchCompanyJobs(company)
            if (rawJobs.isEmpty()) {
                log.debug("Skipped job sync for {} because API returned 0 jobs.", company.slug)
                continue
            }

            val koreaEngJobs = rawJobs
                .filter { JobClassifier.isKoreaLocation(it.locationRaw) }
                .filter { JobClassifier.isEngineeringRole(it.title, it.department) }
                .distinctBy { it.externalId }

            transactions.executeWithoutResult {
                val existingByExternalId = postingRepository.findAllByCompanySlug(company.slug)
                    .associateBy { it.externalId }

                val seenExternalIds = mutableSetOf<String>()
                val toSave = mutableListOf<JobPosting>()

                for (fetched in koreaEngJobs) {
                    seenExternalIds.add(fetched.externalId)
                    val jobFamily = JobClassifier.classifyJobFamily(fetched.title, fetched.department)
                    val career = JobClassifier.extractCareerInfo(
                        title = fetched.title,
                        careerType = fetched.careerType,
                        careerFrom = fetched.careerFrom,
                        careerTo = fetched.careerTo,
                    )
                    val techTags = JobClassifier.extractTechTags(fetched.title, fetched.department, fetched.snippet)
                    val existing = existingByExternalId[fetched.externalId]

                    val posting = if (existing != null) {
                        existing.refresh(
                            title = fetched.title,
                            department = fetched.department,
                            jobFamily = jobFamily,
                            careerLevel = career.level,
                            careerLabel = career.label,
                            locationRaw = fetched.locationRaw,
                            applyUrl = fetched.applyUrl,
                            techTags = techTags,
                            publishedAt = fetched.publishedAt,
                            now = now,
                        )
                        existing
                    } else {
                        newlyAdded++
                        JobPosting(
                            companySlug = company.slug,
                            externalId = fetched.externalId,
                            title = fetched.title,
                            department = fetched.department.take(128),
                            jobFamily = jobFamily,
                            careerLevel = career.level.take(32),
                            careerLabel = career.label.take(32),
                            locationRaw = fetched.locationRaw.take(255),
                            applyUrl = fetched.applyUrl.take(1024),
                            techTags = JobPosting.serializeTechTags(techTags),
                            publishedAt = fetched.publishedAt,
                            lastSeenAt = now,
                            isOpen = true,
                            createdAt = now,
                        )
                    }

                    // 아직 JD AI 분석이 없는 공고만 1회 분석해 DB에 캐싱합니다(일일 호출 상한 적용).
                    if (posting.jdAnalyzedAt == null && analyzedCount < MAX_ANALYSES_PER_RUN) {
                        val jdText = fetched.snippet.ifBlank { jobFetcher.fetchJobDescription(fetched.applyUrl) }
                        if (jdText.length >= MIN_JD_TEXT_LENGTH) {
                            val analysis = jobAnalyzer.analyze(
                                TechJobAnalysisTarget(
                                    companyName = company.nameKo,
                                    title = fetched.title,
                                    jobFamily = jobFamily,
                                    descriptionText = jdText,
                                )
                            )
                            if (analysis != null) {
                                posting.applyJdAnalysis(
                                    problemKo = analysis.problemKo,
                                    roleKo = analysis.roleKo,
                                    expectations = analysis.expectations,
                                    blogTopicKo = analysis.blogTopicKo,
                                    careerLevel = analysis.careerLevel,
                                    careerLabel = analysis.careerLabel,
                                    analyzedAt = now,
                                )
                                analyzedCount++
                            }
                        }
                    }

                    toSave.add(posting)
                }

                for ((externalId, existing) in existingByExternalId) {
                    if (existing.isOpen && externalId !in seenExternalIds) {
                        existing.markClosed()
                        toSave.add(existing)
                        closedCount++
                    }
                }

                if (toSave.isNotEmpty()) {
                    postingRepository.saveAll(toSave)
                }
                totalOpen += koreaEngJobs.size
            }
        }

        val purgedCutoff = now.minus(CLOSED_RETENTION_DAYS, ChronoUnit.DAYS)
        val purgedCount = transactions.execute {
            postingRepository.deleteByIsOpenFalseAndLastSeenAtBefore(purgedCutoff)
        } ?: 0L
        onProgress?.invoke(activeCompanies.size, activeCompanies.size, "완료")

        log.info(
            "Collected tech jobs across {} companies (open={}, newlyAdded={}, closed={}, analyzed={}, purged={})",
            activeCompanies.size,
            totalOpen,
            newlyAdded,
            closedCount,
            analyzedCount,
            purgedCount,
        )

        return CollectTechJobsResult(
            companiesScanned = activeCompanies.size,
            openCount = totalOpen,
            newlyAddedCount = newlyAdded,
            closedCount = closedCount,
            analyzedCount = analyzedCount,
        )
    }

    companion object {
        private const val MAX_LIMIT = 1000
        private const val TOP_TECH_LIMIT = 12
        private const val CLOSED_RETENTION_DAYS = 30L
        private const val MAX_ANALYSES_PER_RUN = 80
        private const val MIN_JD_TEXT_LENGTH = 40
    }
}
