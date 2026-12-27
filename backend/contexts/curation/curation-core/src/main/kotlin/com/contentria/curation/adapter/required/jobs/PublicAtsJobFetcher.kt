package com.contentria.curation.adapter.required.jobs

import com.contentria.curation.application.required.FetchedTechJob
import com.contentria.curation.application.required.TechJobFetcher
import com.contentria.curation.domain.AtsType
import com.contentria.curation.domain.JobCompany
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import tools.jackson.databind.ObjectMapper
import java.time.Instant
import java.time.OffsetDateTime

/**
 * Greenhouse, Ashby, Lever 공개 채용 보드 JSON API를 호출해 기업의 채용 공고를 조회하는 어댑터입니다.
 * 개별 기업 호출이 실패하더라도 예외를 전파하지 않고 빈 목록을 반환해 다른 기업 수집에 영향을 주지 않습니다.
 */
@Component
class PublicAtsJobFetcher(
    private val objectMapper: ObjectMapper,
) : TechJobFetcher {

    private val log = LoggerFactory.getLogger(javaClass)

    private val client: RestClient = RestClient.builder()
        .defaultHeader(HttpHeaders.USER_AGENT, USER_AGENT)
        .build()

    override fun fetchCompanyJobs(company: JobCompany): List<FetchedTechJob> {
        val url = when (company.atsType) {
            AtsType.GREENHOUSE -> "https://boards-api.greenhouse.io/v1/boards/${company.boardSlug}/jobs"
            AtsType.ASHBY -> "https://api.ashbyhq.com/posting-api/job-board/${company.boardSlug}"
            AtsType.LEVER -> "https://api.lever.co/v0/postings/${company.boardSlug}?mode=json"
        }

        return try {
            val body = client.get()
                .uri(url)
                .retrieve()
                .body(String::class.java)
                ?: return emptyList()

            when (company.atsType) {
                AtsType.GREENHOUSE -> parseGreenhouseJson(body, company.slug, company.boardSlug)
                AtsType.ASHBY -> parseAshbyJson(body)
                AtsType.LEVER -> parseLeverJson(body)
            }
        } catch (ex: Exception) {
            log.warn("Failed to fetch jobs for {} ({}): {}", company.slug, company.atsType, ex.message)
            emptyList()
        }
    }

    internal fun parseGreenhouseJson(
        json: String,
        companySlug: String = "",
        boardSlug: String = "",
    ): List<FetchedTechJob> {
        val root = objectMapper.readTree(json)
        val jobsNode = root.path("jobs")
        if (!jobsNode.isArray) return emptyList()

        return jobsNode.mapNotNull { node ->
            val externalId = node.path("id").asText("").trim()
            val title = node.path("title").asText("").trim()
            val rawUrl = node.path("absolute_url").asText("").trim()
            if (externalId.isBlank() || title.isBlank() || rawUrl.isBlank()) return@mapNotNull null
            val applyUrl = resolveGreenhouseApplyUrl(companySlug, boardSlug, externalId, rawUrl)

            val locationRaw = node.path("location").path("name").asText("").trim()
            val departments = node.path("departments")
            val department = if (departments.isArray && departments.size() > 0) {
                departments.path(0).path("name").asText("").trim()
            } else {
                ""
            }
            val publishedAt = parseIsoInstant(node.path("first_published").asText(""))
                ?: parseIsoInstant(node.path("updated_at").asText(""))

            FetchedTechJob(
                externalId = externalId,
                title = title,
                department = department,
                locationRaw = locationRaw,
                applyUrl = applyUrl,
                publishedAt = publishedAt,
            )
        }
    }

    internal fun parseAshbyJson(json: String): List<FetchedTechJob> {
        val root = objectMapper.readTree(json)
        val jobsNode = root.path("jobs")
        if (!jobsNode.isArray) return emptyList()

        return jobsNode.mapNotNull { node ->
            val externalId = node.path("id").asText("").trim()
            val title = node.path("title").asText("").trim()
            val applyUrl = node.path("jobUrl").asText("").trim()
                .ifBlank { node.path("applyUrl").asText("").trim() }
            if (externalId.isBlank() || title.isBlank() || applyUrl.isBlank()) return@mapNotNull null

            val department = node.path("department").asText("").trim()
                .ifBlank { node.path("team").asText("").trim() }
            val locationRaw = node.path("location").asText("").trim()
            val publishedAt = parseIsoInstant(node.path("publishedAt").asText(""))

            FetchedTechJob(
                externalId = externalId,
                title = title,
                department = department,
                locationRaw = locationRaw,
                applyUrl = applyUrl,
                publishedAt = publishedAt,
            )
        }
    }

    internal fun parseLeverJson(json: String): List<FetchedTechJob> {
        val root = objectMapper.readTree(json)
        if (!root.isArray) return emptyList()

        return root.mapNotNull { node ->
            val externalId = node.path("id").asText("").trim()
            val title = node.path("text").asText("").trim()
            val applyUrl = node.path("hostedUrl").asText("").trim()
            if (externalId.isBlank() || title.isBlank() || applyUrl.isBlank()) return@mapNotNull null

            val categories = node.path("categories")
            val department = categories.path("department").asText("").trim()
                .ifBlank { categories.path("team").asText("").trim() }
            val locationRaw = categories.path("location").asText("").trim()
            val createdAtMs = node.path("createdAt").asLong(0L)
            val publishedAt = if (createdAtMs > 0L) Instant.ofEpochMilli(createdAtMs) else null

            FetchedTechJob(
                externalId = externalId,
                title = title,
                department = department,
                locationRaw = locationRaw,
                applyUrl = applyUrl,
                publishedAt = publishedAt,
            )
        }
    }

    /**
     * 일부 기업은 Greenhouse 설정의 Custom Job Board URL이 구 도메인/메인 페이지로 남아 있어
     * `absolute_url`을 그대로 열면 개별 공고가 아닌 회사 홈페이지로 이동합니다.
     * 확인된 예외 기업은 실제 공고 상세 페이지 URL로 정규화합니다.
     */
    internal fun resolveGreenhouseApplyUrl(
        companySlug: String,
        boardSlug: String,
        externalId: String,
        rawUrl: String,
    ): String = when {
        companySlug == "daangn" && rawUrl.contains("about.daangn.com") ->
            "https://careers.daangn.com/jobs/role/$externalId/"
        companySlug == "sendbird" && rawUrl.contains("sendbird.com/careers") ->
            "https://boards.greenhouse.io/embed/job_app?for=${boardSlug.ifBlank { "sendbird" }}&token=$externalId"
        else -> rawUrl
    }

    private fun parseIsoInstant(raw: String?): Instant? {
        if (raw.isNullOrBlank()) return null
        return try {
            OffsetDateTime.parse(raw.trim()).toInstant()
        } catch (_: Exception) {
            try {
                Instant.parse(raw.trim())
            } catch (_: Exception) {
                null
            }
        }
    }

    companion object {
        private const val USER_AGENT = "ContentriaCurationBot/1.0 (+https://www.contentria.com)"
    }
}
