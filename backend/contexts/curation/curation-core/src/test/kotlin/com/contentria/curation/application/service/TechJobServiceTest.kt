package com.contentria.curation.application.service

import com.contentria.curation.application.required.FetchedTechJob
import com.contentria.curation.application.required.JobCompanyRepository
import com.contentria.curation.application.required.JobPostingRepository
import com.contentria.curation.application.required.TechJobFetcher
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
            transactions = noopTxTemplate,
            clock = clock,
        )

        val result = service.collectDaily()
        assertThat(result.openCount).isEqualTo(1)
        assertThat(result.newlyAddedCount).isEqualTo(1)
        assertThat(result.closedCount).isEqualTo(1)

        val page = service.getOpenJobs(region = "서초", family = "백엔드")
        assertThat(page.totalOpenCount).isEqualTo(1)
        assertThat(page.items[0].title).contains("Backend Engineer")
        assertThat(page.items[0].techTags).containsExactly("Kotlin", "Kubernetes")
        assertThat(page.companies).hasSize(1)
        assertThat(page.companies[0].openCount).isEqualTo(1)
        assertThat(store.map { it.externalId })
            .contains("eng-1", "old-closed", "recent-closed-5d")
            .doesNotContain("expired-closed-31d")
    }
}
