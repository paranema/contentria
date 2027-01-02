package com.contentria.curation.application.service

import com.contentria.curation.application.required.FetchedTechJob
import com.contentria.curation.application.required.JobCompanyRepository
import com.contentria.curation.application.required.JobPostingRepository
import com.contentria.curation.application.required.TechJobAnalysisResult
import com.contentria.curation.application.required.TechJobAnalysisTarget
import com.contentria.curation.application.required.TechJobAnalyzer
import com.contentria.curation.application.required.TechJobFetcher
import com.contentria.curation.config.CurationProperties
import com.contentria.curation.domain.AtsType
import com.contentria.curation.domain.JobCompany
import com.contentria.curation.domain.JobPosting
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.TransactionStatus
import org.springframework.transaction.support.SimpleTransactionStatus
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.Collections
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

class TechJobServiceTest {

    private val fixedInstant = Instant.parse("2026-12-27T07:40:00Z")
    private val clock = Clock.fixed(fixedInstant, ZoneOffset.UTC)

    private val noopTxTemplate = TransactionTemplate(object : PlatformTransactionManager {
        override fun getTransaction(definition: TransactionDefinition?): TransactionStatus = SimpleTransactionStatus()
        override fun commit(status: TransactionStatus) {}
        override fun rollback(status: TransactionStatus) {}
    })

    @Test
    fun `한국 엔지니어링 공고만 필터링해 수집하고 사라진 공고는 마감 처리한다`() {
        val company = JobCompany(
            slug = "daangn",
            nameKo = "당근",
            nameEn = "Karrot",
            atsType = AtsType.GREENHOUSE,
            boardSlug = "daangn",
            officeRegion = "서초",
            officeAddress = "서울 서초구 강남대로 465",
            latitude = 37.5048,
            longitude = 127.0245,
            careersUrl = "https://about.daangn.com/jobs",
        )
        val store = mutableListOf(
            JobPosting(
                companySlug = "daangn",
                externalId = "old-closed",
                title = "Backend Engineer (Kotlin)",
                department = "Engineering",
                jobFamily = "백엔드",
                locationRaw = "Seoul, Korea",
                applyUrl = "https://example.com/old",
                techTags = "Kotlin",
                publishedAt = fixedInstant.minusSeconds(86400),
                lastSeenAt = fixedInstant.minusSeconds(86400),
                isOpen = true,
                createdAt = fixedInstant.minusSeconds(86400),
            ),
            JobPosting(
                companySlug = "daangn",
                externalId = "expired-closed-31d",
                title = "Old Backend Engineer",
                department = "Engineering",
                jobFamily = "백엔드",
                locationRaw = "Seoul, Korea",
                applyUrl = "https://example.com/expired",
                techTags = "Kotlin",
                publishedAt = fixedInstant.minus(35, ChronoUnit.DAYS),
                lastSeenAt = fixedInstant.minus(31, ChronoUnit.DAYS),
                isOpen = false,
                createdAt = fixedInstant.minus(35, ChronoUnit.DAYS),
            ),
            JobPosting(
                companySlug = "daangn",
                externalId = "recent-closed-5d",
                title = "Recent Closed Backend Engineer",
                department = "Engineering",
                jobFamily = "백엔드",
                locationRaw = "Seoul, Korea",
                applyUrl = "https://example.com/recent-closed",
                techTags = "Kotlin",
                publishedAt = fixedInstant.minus(10, ChronoUnit.DAYS),
                lastSeenAt = fixedInstant.minus(5, ChronoUnit.DAYS),
                isOpen = false,
                createdAt = fixedInstant.minus(10, ChronoUnit.DAYS),
            ),
        )

        val service = TechJobService(
            companyRepository = object : JobCompanyRepository {
                override fun findAllByIsActiveTrueOrderByNameKoAsc() = listOf(company)
                override fun saveAll(companies: Iterable<JobCompany>) = companies.toList()
            },
            postingRepository = object : JobPostingRepository {
                override fun findAllByIsOpenTrueOrderByPublishedAtDescCreatedAtDesc() =
                    store.filter { it.isOpen }.sortedByDescending { it.publishedAt ?: it.createdAt }

                override fun findAllByCompanySlug(companySlug: String) =
                    store.filter { it.companySlug == companySlug }

                override fun saveAll(postings: Iterable<JobPosting>): List<JobPosting> {
                    val list = postings.toList()
                    for (p in list) {
                        val idx = store.indexOfFirst { it.id == p.id }
                        if (idx >= 0) store[idx] = p else store.add(p)
                    }
                    return list
                }

                override fun deleteByIsOpenFalseAndLastSeenAtBefore(cutoff: Instant): Long {
                    val before = store.size
                    store.removeIf { !it.isOpen && it.lastSeenAt.isBefore(cutoff) }
                    return (before - store.size).toLong()
                }
            },
            jobFetcher = object : TechJobFetcher {
                override fun fetchCompanyJobs(company: JobCompany) = listOf(
                    FetchedTechJob(
                        externalId = "eng-1",
                        title = "Senior Backend Engineer (Kotlin, Kubernetes)",
                        department = "Platform",
                        locationRaw = "Seoul, South Korea",
                        applyUrl = "https://example.com/eng-1",
                        snippet = "대규모 트래픽 환경에서 실시간 분산 백엔드 아키텍처를 설계하고 장애 복원력을 높이는 역할을 맡습니다.",
                        publishedAt = fixedInstant,
                    ),
                    FetchedTechJob(
                        externalId = "sales-1",
                        title = "Enterprise Account Executive",
                        department = "Sales",
                        locationRaw = "Seoul, South Korea",
                        applyUrl = "https://example.com/sales-1",
                    ),
                    FetchedTechJob(
                        externalId = "non-eng-cloud-1",
                        title = "[쿠팡] 구매담당자 (Cloud Procurement)",
                        department = "Procurement",
                        locationRaw = "Seoul, South Korea",
                        applyUrl = "https://example.com/non-eng-cloud-1",
                    ),
                    FetchedTechJob(
                        externalId = "non-eng-pmo-1",
                        title = "Principal, Program Management (Security PMO)",
                        department = "Security",
                        locationRaw = "Seoul, South Korea",
                        applyUrl = "https://example.com/non-eng-pmo-1",
                    ),
                    FetchedTechJob(
                        externalId = "non-eng-compliance-1",
                        title = "[쿠팡페이] IT & AI Compliance 담당자",
                        department = "Compliance",
                        locationRaw = "Seoul, South Korea",
                        applyUrl = "https://example.com/non-eng-compliance-1",
                    ),
                    FetchedTechJob(
                        externalId = "us-eng-1",
                        title = "Software Engineer",
                        department = "Engineering",
                        locationRaw = "San Francisco, CA",
                        applyUrl = "https://example.com/us-eng-1",
                    ),
                )
            },
            jobAnalyzer = object : TechJobAnalyzer {
                override fun analyze(target: TechJobAnalysisTarget) = TechJobAnalysisResult(
                    problemKo = "대규모 트래픽 환경의 분산 백엔드 안정성과 지연 시간 문제를 해결합니다.",
                    roleKo = "핵심 결제·주문 API 아키텍처를 설계하고 운영합니다.",
                    expectations = listOf("대용량 트래픽 장애 대응 경험이 있는 분을 찾습니다."),
                    blogTopicKo = "대규모 트래픽 환경에서의 분산 락과 장애 복구 사례를 정리해 보세요.",
                    careerLevel = "경력",
                    careerLabel = "경력 5년↑",
                )
            },
            transactions = noopTxTemplate,
            clock = clock,
        )

        val result = service.collectDaily()
        assertThat(result.openCount).isEqualTo(1)
        assertThat(result.newlyAddedCount).isEqualTo(1)
        assertThat(result.closedCount).isEqualTo(1)
        assertThat(result.analyzedCount).isEqualTo(1)

        // 2회차 재수집 시 이미 분석된 공고는 재호출하지 않고 기존 경력 정보도 보존해야 합니다.
        val secondResult = service.collectDaily()
        assertThat(secondResult.analyzedCount).isEqualTo(0)

        val page = service.getOpenJobs(region = "서초", family = "백엔드")
        assertThat(page.totalOpenCount).isEqualTo(1)
        assertThat(page.items[0].title).contains("Backend Engineer")
        assertThat(page.items[0].techTags).containsExactly("Kotlin", "Kubernetes")
        assertThat(page.items[0].problemKo).contains("분산 백엔드")
        // 제목의 Senior로 1차 분류된 단순 "경력"이 JD 분석 결과("경력 5년↑")로 업그레이드되고 재수집 후에도 유지되어야 합니다.
        assertThat(page.items[0].careerLabel).isEqualTo("경력 5년↑")
        assertThat(page.items[0].expectations).hasSize(1)
        assertThat(page.items[0].blogTopicKo).contains("장애 복구")
        assertThat(page.companies).hasSize(1)
        assertThat(page.companies[0].openCount).isEqualTo(1)
        assertThat(store.map { it.externalId })
            .contains("eng-1", "old-closed", "recent-closed-5d")
            .doesNotContain("expired-closed-31d")
    }

    @Test
    fun `멀티 스레드로 여러 기업을 병렬 수집하고 회당 JD 분석 상한을 원자적으로 지킨다`() {
        val companies = (1..6).map { idx ->
            JobCompany(
                slug = "company-$idx",
                nameKo = "기업$idx",
                nameEn = "Company $idx",
                atsType = AtsType.GREENHOUSE,
                boardSlug = "company-$idx",
                officeRegion = "강남",
                officeAddress = "서울 강남구",
                latitude = 37.5,
                longitude = 127.0,
                careersUrl = "https://example.com/company-$idx",
            )
        }
        val store = Collections.synchronizedList(mutableListOf<JobPosting>())
        val analyzerCalls = AtomicInteger(0)
        val workerThreads = CopyOnWriteArrayList<String>()

        val service = TechJobService(
            companyRepository = object : JobCompanyRepository {
                override fun findAllByIsActiveTrueOrderByNameKoAsc() = companies
                override fun saveAll(companies: Iterable<JobCompany>) = companies.toList()
            },
            postingRepository = object : JobPostingRepository {
                override fun findAllByIsOpenTrueOrderByPublishedAtDescCreatedAtDesc() =
                    synchronized(store) { store.filter { it.isOpen } }

                override fun findAllByCompanySlug(companySlug: String) =
                    synchronized(store) { store.filter { it.companySlug == companySlug } }

                override fun saveAll(postings: Iterable<JobPosting>): List<JobPosting> {
                    val list = postings.toList()
                    synchronized(store) {
                        for (p in list) {
                            val idx = store.indexOfFirst { it.id == p.id }
                            if (idx >= 0) store[idx] = p else store.add(p)
                        }
                    }
                    return list
                }

                override fun deleteByIsOpenFalseAndLastSeenAtBefore(cutoff: Instant): Long = 0L
            },
            jobFetcher = object : TechJobFetcher {
                override fun fetchCompanyJobs(company: JobCompany): List<FetchedTechJob> {
                    workerThreads.add(Thread.currentThread().name)
                    return (1..2).map { n ->
                        FetchedTechJob(
                            externalId = "${company.slug}-job-$n",
                            title = "Backend Engineer $n",
                            department = "Engineering",
                            locationRaw = "Seoul, South Korea",
                            applyUrl = "https://example.com/${company.slug}/$n",
                            snippet = "대규모 트래픽 분산 백엔드 시스템을 설계하고 안정적으로 운영하는 포지션입니다.",
                            publishedAt = fixedInstant,
                        )
                    }
                }
            },
            jobAnalyzer = object : TechJobAnalyzer {
                override fun analyze(target: TechJobAnalysisTarget): TechJobAnalysisResult {
                    analyzerCalls.incrementAndGet()
                    return TechJobAnalysisResult(
                        problemKo = "분산 백엔드 확장성 문제를 해결합니다.",
                        roleKo = "핵심 API를 설계하고 운영합니다.",
                        expectations = listOf("대용량 트래픽 처리 경험이 있는 분을 찾습니다."),
                        blogTopicKo = "대규모 트래픽 처리 아키텍처를 정리해 보세요.",
                        careerLevel = "경력",
                        careerLabel = "경력 3년↑",
                    )
                }
            },
            transactions = noopTxTemplate,
            clock = clock,
            properties = CurationProperties(
                techJobs = CurationProperties.TechJobs(
                    concurrency = 4,
                    maxAnalysesPerRun = 5,
                ),
            ),
        )

        val progressCompleted = CopyOnWriteArrayList<Int>()
        val result = service.collectDaily { completed, _, _ -> progressCompleted.add(completed) }

        assertThat(result.companiesScanned).isEqualTo(6)
        assertThat(result.openCount).isEqualTo(12)
        assertThat(result.newlyAddedCount).isEqualTo(12)
        assertThat(result.analyzedCount).isEqualTo(5)
        assertThat(analyzerCalls.get()).isEqualTo(5)
        assertThat(store).hasSize(12)
        assertThat(workerThreads.any { it.startsWith("tech-job-collector-") }).isTrue()
        assertThat(progressCompleted.first()).isEqualTo(0)
        assertThat(progressCompleted.last()).isEqualTo(6)
    }

    @Test
    fun `오픈 공고 조회 스냅샷은 TTL 동안 캐시되고 만료되거나 수집 완료 시 갱신된다`() {
        val company = JobCompany(
            slug = "daangn",
            nameKo = "당근",
            nameEn = "Karrot",
            atsType = AtsType.GREENHOUSE,
            boardSlug = "daangn",
            officeRegion = "서초",
            officeAddress = "서울 서초구 강남대로 465",
            latitude = 37.5048,
            longitude = 127.0245,
            careersUrl = "https://about.daangn.com/jobs",
        )
        val store = mutableListOf(
            JobPosting(
                companySlug = "daangn",
                externalId = "job-1",
                title = "Backend Engineer",
                department = "Engineering",
                jobFamily = "백엔드",
                locationRaw = "Seoul, Korea",
                applyUrl = "https://example.com/job-1",
                techTags = "Kotlin",
                publishedAt = fixedInstant,
                lastSeenAt = fixedInstant,
                isOpen = true,
                createdAt = fixedInstant,
            ),
        )
        var currentTime = fixedInstant
        val mutableClock = object : Clock() {
            override fun getZone() = ZoneOffset.UTC
            override fun withZone(zone: java.time.ZoneId) = this
            override fun instant() = currentTime
        }
        val postingReadCount = AtomicInteger(0)

        val service = TechJobService(
            companyRepository = object : JobCompanyRepository {
                override fun findAllByIsActiveTrueOrderByNameKoAsc() = listOf(company)
                override fun saveAll(companies: Iterable<JobCompany>) = companies.toList()
            },
            postingRepository = object : JobPostingRepository {
                override fun findAllByIsOpenTrueOrderByPublishedAtDescCreatedAtDesc(): List<JobPosting> {
                    postingReadCount.incrementAndGet()
                    return store.filter { it.isOpen }
                }

                override fun findAllByCompanySlug(companySlug: String) = store.filter { it.companySlug == companySlug }
                override fun saveAll(postings: Iterable<JobPosting>) = postings.toList()
                override fun deleteByIsOpenFalseAndLastSeenAtBefore(cutoff: Instant) = 0L
            },
            jobFetcher = object : TechJobFetcher {
                override fun fetchCompanyJobs(company: JobCompany) = emptyList<FetchedTechJob>()
            },
            jobAnalyzer = object : TechJobAnalyzer {
                override fun analyze(target: TechJobAnalysisTarget) = null
            },
            transactions = noopTxTemplate,
            clock = mutableClock,
        )

        // TTL 이내 반복 조회는 DB를 한 번만 읽어야 합니다.
        assertThat(service.getOpenJobs().totalOpenCount).isEqualTo(1)
        currentTime = currentTime.plus(TechJobService.SNAPSHOT_CACHE_TTL.minusSeconds(1))
        assertThat(service.getOpenJobs(family = "백엔드").totalOpenCount).isEqualTo(1)
        assertThat(postingReadCount.get()).isEqualTo(1)

        // TTL 만료 후에는 DB에서 다시 읽어옵니다.
        currentTime = currentTime.plusSeconds(1)
        assertThat(service.getOpenJobs().totalOpenCount).isEqualTo(1)
        assertThat(postingReadCount.get()).isEqualTo(2)

        // TTL 이내라도 collectDaily 실행 후에는 캐시가 즉시 무효화됩니다.
        service.collectDaily()
        assertThat(service.getOpenJobs().totalOpenCount).isEqualTo(1)
        assertThat(postingReadCount.get()).isEqualTo(3)
    }
}
