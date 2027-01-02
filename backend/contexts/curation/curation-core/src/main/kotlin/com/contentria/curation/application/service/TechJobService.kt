package com.contentria.curation.application.service

import com.contentria.curation.application.provided.CollectTechJobsResult
import com.contentria.curation.application.provided.CollectTechJobsUseCase
import com.contentria.curation.application.provided.CompanyFinancialsSummary
import com.contentria.curation.application.provided.JobCompanySummary
import com.contentria.curation.application.provided.TechJobItem
import com.contentria.curation.application.provided.TechJobQuery
import com.contentria.curation.application.provided.TechJobsPage
import com.contentria.curation.application.provided.TechTagCount
import com.contentria.curation.application.required.CompanyFinancialsFetcher
import com.contentria.curation.application.required.JobCompanyRepository
import com.contentria.curation.application.required.JobPostingRepository
import com.contentria.curation.application.required.TechJobAnalysisResult
import com.contentria.curation.application.required.TechJobAnalysisTarget
import com.contentria.curation.application.required.TechJobAnalyzer
import com.contentria.curation.application.required.TechJobFetcher
import com.contentria.curation.config.CurationProperties
import com.contentria.curation.domain.JobClassifier
import com.contentria.curation.domain.JobCompany
import com.contentria.curation.domain.JobPosting
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.concurrent.Executors
import java.util.concurrent.ThreadFactory
import java.util.concurrent.atomic.AtomicInteger

@Service
class TechJobService @Autowired constructor(
    private val companyRepository: JobCompanyRepository,
    private val postingRepository: JobPostingRepository,
    private val jobFetcher: TechJobFetcher,
    private val jobAnalyzer: TechJobAnalyzer,
    private val transactions: TransactionTemplate,
    private val clock: Clock,
    private val properties: CurationProperties = CurationProperties(),
    private val financialsFetcher: CompanyFinancialsFetcher = CompanyFinancialsFetcher.NOOP,
) : TechJobQuery, CollectTechJobsUseCase {

    private val log = LoggerFactory.getLogger(javaClass)
    private val snapshotLock = Any()

    @Volatile
    private var cachedSnapshot: OpenJobsSnapshot? = null

    override fun getOpenJobs(
        region: String?,
        family: String?,
        company: String?,
        tech: String?,
        query: String?,
        limit: Int,
    ): TechJobsPage {
        val snapshot = currentSnapshot()
        if (snapshot.items.isEmpty()) {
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

        val normalizedRegion = region?.trim()?.takeIf(String::isNotEmpty)
        val normalizedFamily = family?.trim()?.takeIf(String::isNotEmpty)
        val normalizedCompany = company?.trim()?.takeIf(String::isNotEmpty)
        val normalizedTech = tech?.trim()?.takeIf(String::isNotEmpty)
        val normalizedQuery = query?.trim()?.lowercase()?.takeIf(String::isNotEmpty)
        val clampedLimit = limit.coerceIn(1, MAX_LIMIT)

        val filtered = snapshot.items.filter { item ->
            val matchesRegion = normalizedRegion == null || item.officeRegion.equals(normalizedRegion, ignoreCase = true)
            val matchesFamily = normalizedFamily == null || item.jobFamily.equals(normalizedFamily, ignoreCase = true)
            val matchesCompany = normalizedCompany == null || item.companySlug.equals(normalizedCompany, ignoreCase = true)
            val matchesTech = normalizedTech == null || item.techTags.any { it.equals(normalizedTech, ignoreCase = true) }
            val matchesQuery = normalizedQuery == null ||
                item.title.lowercase().contains(normalizedQuery) ||
                item.companyNameKo.lowercase().contains(normalizedQuery) ||
                item.companyNameEn.lowercase().contains(normalizedQuery) ||
                item.department.lowercase().contains(normalizedQuery)
            matchesRegion && matchesFamily && matchesCompany && matchesTech && matchesQuery
        }

        return TechJobsPage(
            totalOpenCount = filtered.size,
            lastUpdatedAt = snapshot.lastUpdatedAt,
            regions = snapshot.regions,
            families = snapshot.families,
            topTechTags = snapshot.topTechTags,
            companies = snapshot.companies,
            items = filtered.take(clampedLimit),
        )
    }

    private fun currentSnapshot(): OpenJobsSnapshot {
        val now = clock.instant()
        val cached = cachedSnapshot
        if (cached != null && now.isBefore(cached.expiresAt)) {
            return cached
        }
        synchronized(snapshotLock) {
            val currentNow = clock.instant()
            val rechecked = cachedSnapshot
            if (rechecked != null && currentNow.isBefore(rechecked.expiresAt)) {
                return rechecked
            }
            val loaded = loadSnapshot(currentNow)
            cachedSnapshot = loaded
            return loaded
        }
    }

    private fun loadSnapshot(now: Instant): OpenJobsSnapshot {
        val expiresAt = now.plus(SNAPSHOT_CACHE_TTL)
        val companiesBySlug = companyRepository.findAllByIsActiveTrueOrderByNameKoAsc()
            .associateBy { it.slug }
        val openPostings = postingRepository.findAllByIsOpenTrueOrderByPublishedAtDescCreatedAtDesc()
            .filter { it.companySlug in companiesBySlug }

        if (openPostings.isEmpty()) {
            return OpenJobsSnapshot(
                expiresAt = expiresAt,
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
                    financials = comp.toFinancialsSummary(),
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

        val items = openPostings.map { posting ->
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

        return OpenJobsSnapshot(
            expiresAt = expiresAt,
            lastUpdatedAt = lastUpdatedAt,
            regions = regions,
            families = families,
            topTechTags = topTechTags,
            companies = companies,
            items = items,
        )
    }

    private fun invalidateSnapshotCache() {
        cachedSnapshot = null
    }

    override fun collectDaily(
        onProgress: ((completedCompanies: Int, totalCompanies: Int, companyName: String) -> Unit)?,
    ): CollectTechJobsResult {
        val now = clock.instant()
        val activeCompanies = companyRepository.findAllByIsActiveTrueOrderByNameKoAsc()
        val concurrency = properties.techJobs.effectiveConcurrency()
        val maxAnalyses = properties.techJobs.effectiveMaxAnalysesPerRun()

        val totalOpen = AtomicInteger(0)
        val newlyAdded = AtomicInteger(0)
        val closedCount = AtomicInteger(0)
        val analyzedCount = AtomicInteger(0)
        val completedCompanies = AtomicInteger(0)
        val remainingAnalysisBudget = AtomicInteger(maxAnalyses)

        val runForCompany: (JobCompany) -> Unit = { company ->
            try {
                collectCompany(
                    company = company,
                    now = now,
                    remainingAnalysisBudget = remainingAnalysisBudget,
                    totalOpen = totalOpen,
                    newlyAdded = newlyAdded,
                    closedCount = closedCount,
                    analyzedCount = analyzedCount,
                )
            } catch (ex: Exception) {
                log.warn("Unexpected failure while collecting tech jobs for {}: {}", company.slug, ex.message, ex)
            } finally {
                onProgress?.invoke(completedCompanies.incrementAndGet(), activeCompanies.size, company.nameKo)
            }
        }

        if (activeCompanies.isNotEmpty()) {
            onProgress?.invoke(0, activeCompanies.size, "수집 시작")
        }

        if (concurrency <= 1 || activeCompanies.size <= 1) {
            for (company in activeCompanies) {
                runForCompany(company)
            }
        } else {
            val poolSize = minOf(concurrency, activeCompanies.size)
            val threadSeq = AtomicInteger(1)
            val executor = Executors.newFixedThreadPool(
                poolSize,
                ThreadFactory { runnable ->
                    Thread(runnable, "tech-job-collector-${threadSeq.getAndIncrement()}").apply {
                        isDaemon = true
                    }
                },
            )
            try {
                val futures = activeCompanies.map { company ->
                    executor.submit { runForCompany(company) }
                }
                for (future in futures) {
                    future.get()
                }
            } finally {
                executor.shutdown()
            }
        }

        val purgedCutoff = now.minus(CLOSED_RETENTION_DAYS, ChronoUnit.DAYS)
        val purgedCount = transactions.execute {
            postingRepository.deleteByIsOpenFalseAndLastSeenAtBefore(purgedCutoff)
        } ?: 0L

        refreshCompanyFinancials(activeCompanies, now)
        invalidateSnapshotCache()
        onProgress?.invoke(activeCompanies.size, activeCompanies.size, "완료")

        log.info(
            "Collected tech jobs across {} companies (concurrency={}, maxAnalyses={}, open={}, newlyAdded={}, closed={}, analyzed={}, purged={})",
            activeCompanies.size,
            concurrency,
            maxAnalyses,
            totalOpen.get(),
            newlyAdded.get(),
            closedCount.get(),
            analyzedCount.get(),
            purgedCount,
        )

        return CollectTechJobsResult(
            companiesScanned = activeCompanies.size,
            openCount = totalOpen.get(),
            newlyAddedCount = newlyAdded.get(),
            closedCount = closedCount.get(),
            analyzedCount = analyzedCount.get(),
        )
    }

    private fun collectCompany(
        company: JobCompany,
        now: Instant,
        remainingAnalysisBudget: AtomicInteger,
        totalOpen: AtomicInteger,
        newlyAdded: AtomicInteger,
        closedCount: AtomicInteger,
        analyzedCount: AtomicInteger,
    ) {
        val rawJobs = jobFetcher.fetchCompanyJobs(company)
        if (rawJobs.isEmpty()) {
            log.debug("Skipped job sync for {} because API returned 0 jobs.", company.slug)
            return
        }

        val koreaEngJobs = rawJobs
            .filter { JobClassifier.isKoreaLocation(it.locationRaw) }
            .filter { JobClassifier.isEngineeringRole(it.title, it.department) }
            .distinctBy { it.externalId }

        // 외부 HTTP(JD 본문 조회)와 LLM 분석은 DB 트랜잭션 밖에서 먼저 수행해 커넥션 점유를 줄입니다.
        val alreadyAnalyzedIds = postingRepository.findAllByCompanySlug(company.slug)
            .asSequence()
            .filter { it.jdAnalyzedAt != null }
            .map { it.externalId }
            .toSet()

        val analysesByExternalId = mutableMapOf<String, TechJobAnalysisResult>()
        for (fetched in koreaEngJobs) {
            if (fetched.externalId in alreadyAnalyzedIds) continue
            if (remainingAnalysisBudget.get() <= 0) break

            val jdText = fetched.snippet.ifBlank { jobFetcher.fetchJobDescription(fetched.applyUrl) }
            if (jdText.length < MIN_JD_TEXT_LENGTH) continue
            if (!tryReserveAnalysisSlot(remainingAnalysisBudget)) break

            val jobFamily = JobClassifier.classifyJobFamily(fetched.title, fetched.department)
            val analysis = jobAnalyzer.analyze(
                TechJobAnalysisTarget(
                    companyName = company.nameKo,
                    title = fetched.title,
                    jobFamily = jobFamily,
                    descriptionText = jdText,
                )
            )
            if (analysis != null) {
                analysesByExternalId[fetched.externalId] = analysis
            } else {
                remainingAnalysisBudget.incrementAndGet()
            }
        }

        transactions.executeWithoutResult {
            val existingByExternalId = postingRepository.findAllByCompanySlug(company.slug)
                .associateBy { it.externalId }

            val seenExternalIds = mutableSetOf<String>()
            val toSave = mutableListOf<JobPosting>()
            var companyNewlyAdded = 0
            var companyClosed = 0
            var companyAnalyzed = 0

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
                    companyNewlyAdded++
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

                val analysis = analysesByExternalId[fetched.externalId]
                if (posting.jdAnalyzedAt == null && analysis != null) {
                    posting.applyJdAnalysis(
                        problemKo = analysis.problemKo,
                        roleKo = analysis.roleKo,
                        expectations = analysis.expectations,
                        blogTopicKo = analysis.blogTopicKo,
                        careerLevel = analysis.careerLevel,
                        careerLabel = analysis.careerLabel,
                        analyzedAt = now,
                    )
                    companyAnalyzed++
                }

                toSave.add(posting)
            }

            for ((externalId, existing) in existingByExternalId) {
                if (existing.isOpen && externalId !in seenExternalIds) {
                    existing.markClosed()
                    toSave.add(existing)
                    companyClosed++
                }
            }

            if (toSave.isNotEmpty()) {
                postingRepository.saveAll(toSave)
            }
            totalOpen.addAndGet(koreaEngJobs.size)
            newlyAdded.addAndGet(companyNewlyAdded)
            closedCount.addAndGet(companyClosed)
            analyzedCount.addAndGet(companyAnalyzed)
        }
    }

    private fun tryReserveAnalysisSlot(remainingBudget: AtomicInteger): Boolean {
        while (true) {
            val current = remainingBudget.get()
            if (current <= 0) return false
            if (remainingBudget.compareAndSet(current, current - 1)) return true
        }
    }

    private fun refreshCompanyFinancials(activeCompanies: List<JobCompany>, now: Instant) {
        val staleCutoff = now.minus(FINANCIALS_REFRESH_DAYS, ChronoUnit.DAYS)
        val targets = activeCompanies.filter { comp ->
            !comp.dartCorpName.isNullOrBlank() &&
                (comp.financialsUpdatedAt == null || comp.financialsUpdatedAt!!.isBefore(staleCutoff))
        }
        if (targets.isEmpty()) return

        val fetchedBySlug = try {
            financialsFetcher.fetchAll(targets)
        } catch (ex: Exception) {
            log.warn("Failed to fetch DART company financials: {}", ex.message, ex)
            return
        }
        if (fetchedBySlug.isEmpty()) return

        val updated = mutableListOf<JobCompany>()
        for (company in targets) {
            val fin = fetchedBySlug[company.slug] ?: continue
            company.updateFinancials(
                corpCode = fin.corpCode,
                fiscalYear = fin.fiscalYear,
                revenueKrw = fin.revenueKrw,
                prevRevenueKrw = fin.prevRevenueKrw,
                operatingProfitKrw = fin.operatingProfitKrw,
                netIncomeKrw = fin.netIncomeKrw,
                employeeCount = fin.employeeCount,
                avgSalaryKrw = fin.avgSalaryKrw,
                auditRceptNo = fin.auditRceptNo,
                auditReportName = fin.auditReportName,
                updatedAt = now,
            )
            updated.add(company)
        }
        if (updated.isNotEmpty()) {
            transactions.executeWithoutResult {
                companyRepository.saveAll(updated)
            }
            log.info("Updated DART financials for {} companies", updated.size)
        }
    }

    private fun JobCompany.toFinancialsSummary(): CompanyFinancialsSummary? {
        val hasNumeric = fiscalYear != null &&
            (revenueKrw != null || operatingProfitKrw != null || netIncomeKrw != null)
        val auditUrl = dartAuditRceptNo?.trim()?.takeIf(String::isNotEmpty)
            ?.let { "https://dart.fss.or.kr/dsaf001/main.do?rcpNo=$it" }
        if (!hasNumeric && auditUrl == null) return null
        return CompanyFinancialsSummary(
            fiscalYear = if (hasNumeric) fiscalYear else null,
            revenueKrw = revenueKrw,
            revenueGrowthPct = revenueGrowthPct(),
            operatingProfitKrw = operatingProfitKrw,
            netIncomeKrw = netIncomeKrw,
            employeeCount = employeeCount,
            avgSalaryKrw = avgSalaryKrw,
            auditReportUrl = auditUrl,
            auditReportName = dartAuditReportName,
        )
    }

    private class OpenJobsSnapshot(
        val expiresAt: Instant,
        val lastUpdatedAt: Instant?,
        val regions: List<String>,
        val families: List<String>,
        val topTechTags: List<TechTagCount>,
        val companies: List<JobCompanySummary>,
        val items: List<TechJobItem>,
    )

    companion object {
        private const val MAX_LIMIT = 1000
        private const val TOP_TECH_LIMIT = 12
        private const val CLOSED_RETENTION_DAYS = 30L
        private const val FINANCIALS_REFRESH_DAYS = 30L
        private const val MIN_JD_TEXT_LENGTH = 40
        internal val SNAPSHOT_CACHE_TTL: Duration = Duration.ofMinutes(5)
    }
}
