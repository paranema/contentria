package com.contentria.curation.adapter.required.jobs

import com.contentria.curation.adapter.required.http.CurationHttpClients
import com.contentria.curation.application.required.FetchedTechJob
import com.contentria.curation.application.required.TechJobFetcher
import com.contentria.curation.domain.AtsType
import com.contentria.curation.domain.JobClassifier
import com.contentria.curation.domain.JobCompany
import org.jsoup.Jsoup
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import tools.jackson.databind.ObjectMapper
import java.net.URI
import java.time.Duration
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

    private val client: RestClient = CurationHttpClients.restClientBuilder(
        connectTimeout = Duration.ofSeconds(10),
        readTimeout = Duration.ofSeconds(25),
    )
        .defaultHeader(HttpHeaders.USER_AGENT, USER_AGENT)
        .build()

    override fun fetchCompanyJobs(company: JobCompany): List<FetchedTechJob> {
        val url = when (company.atsType) {
            // 글로벌 대형 Greenhouse 보드(수백~수천 건)에 ?content=true를 붙이면 해외 공고 HTML 본문까지
            // 수십 MB씩 내려받아 힙 OOM을 유발하므로 목록만 조회하고, 한국 공고 JD 본문은 개별 조회합니다.
            AtsType.GREENHOUSE -> "https://boards-api.greenhouse.io/v1/boards/${company.boardSlug}/jobs"
            AtsType.ASHBY -> "https://api.ashbyhq.com/posting-api/job-board/${company.boardSlug}"
            AtsType.LEVER -> "https://api.lever.co/v0/postings/${company.boardSlug}?mode=json"
            AtsType.GREETING, AtsType.GREETING_LINKS -> "https://${company.boardSlug}"
        }

        return try {
            // 일부 사이트(예: 오늘의집)가 Content-Type 헤더에 charset=utf-8을 생략해 ISO-8859-1로 깨지는 문제를 방지합니다.
            val body = client.get()
                .uri(url)
                .retrieve()
                .body(ByteArray::class.java)
                ?.toString(Charsets.UTF_8)
                ?: return emptyList()

            when (company.atsType) {
                AtsType.GREENHOUSE -> parseGreenhouseJson(body, company.slug, company.boardSlug)
                AtsType.ASHBY -> parseAshbyJson(body)
                AtsType.LEVER -> parseLeverJson(body)
                AtsType.GREETING -> parseGreetingHtml(body, url, company.officeRegion)
                AtsType.GREETING_LINKS -> parseGreetingLinksHtml(body, company.officeRegion)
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
            val snippet = stripHtml(node.path("content").asText(""))

            FetchedTechJob(
                externalId = externalId,
                title = title,
                department = department,
                locationRaw = locationRaw,
                applyUrl = applyUrl,
                snippet = snippet,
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
            val snippet = if (locationRaw.isBlank() || JobClassifier.isKoreaLocation(locationRaw)) {
                node.path("descriptionPlain").asText("").trim()
                    .ifBlank { stripHtml(node.path("descriptionHtml").asText("")) }
                    .take(MAX_JD_SNIPPET_CHARS)
            } else {
                ""
            }

            FetchedTechJob(
                externalId = externalId,
                title = title,
                department = department,
                locationRaw = locationRaw,
                applyUrl = applyUrl,
                snippet = snippet,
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
            val snippet = if (locationRaw.isBlank() || JobClassifier.isKoreaLocation(locationRaw)) {
                buildString {
                    val intro = node.path("descriptionPlain").asText("").trim()
                    if (intro.isNotBlank()) appendLine(intro)
                    val lists = node.path("lists")
                    if (lists.isArray) {
                        for (section in lists) {
                            val heading = section.path("text").asText("").trim()
                            val body = stripHtml(section.path("content").asText(""))
                            if (heading.isNotBlank()) appendLine(heading)
                            if (body.isNotBlank()) appendLine(body)
                        }
                    }
                }.trim().take(MAX_JD_SNIPPET_CHARS)
            } else {
                ""
            }

            FetchedTechJob(
                externalId = externalId,
                title = title,
                department = department,
                locationRaw = locationRaw,
                applyUrl = applyUrl,
                snippet = snippet,
                publishedAt = publishedAt,
            )
        }
    }

    /**
     * 그리팅(GreetingHR) 기반 공개 채용 페이지의 Next.js `__NEXT_DATA__`에서 공고 목록을 추출합니다.
     * `robots.txt`에서 허용된 공개 페이지만 대상으로 하며, 개별 공고는 공식 채용 도메인(`/ko/o/{id}`)으로 연결합니다.
     */
    internal fun parseGreetingHtml(
        html: String,
        pageUrl: String,
        defaultRegion: String,
    ): List<FetchedTechJob> {
        val nextDataJson = Jsoup.parse(html)
            .selectFirst("script#__NEXT_DATA__")
            ?.data()
            ?.takeIf(String::isNotBlank)
            ?: return emptyList()

        val root = objectMapper.readTree(nextDataJson)
        val queries = root.path("props").path("pageProps").path("dehydratedState").path("queries")
        if (!queries.isArray) return emptyList()

        val openingsNode = queries.firstOrNull { query ->
            val key = query.path("queryKey")
            key.isArray && key.size() == 1 && key.path(0).asText("") == "openings"
        }?.path("state")?.path("data") ?: return emptyList()

        if (!openingsNode.isArray) return emptyList()

        val host = runCatching { URI.create(pageUrl).host }.getOrNull().orEmpty()
        if (host.isBlank()) return emptyList()

        return openingsNode.mapNotNull { node ->
            val openingId = node.path("openingId").asText("").trim()
            val title = node.path("title").asText("").trim()
            if (openingId.isBlank() || title.isBlank()) return@mapNotNull null

            val firstPos = node.path("openingJobPosition").path("openingJobPositions").path(0)
            val department = firstPos.path("workspaceJob").path("job").asText("").trim()
                .ifBlank { firstPos.path("workspaceOccupation").path("occupation").asText("").trim() }
            val placeLocation = firstPos.path("workspacePlace").path("location").asText("").trim()
            val isOverseas = OVERSEAS_LOCATION_KEYWORDS.any { keyword ->
                placeLocation.lowercase().contains(keyword) || title.lowercase().contains(keyword)
            }
            val locationRaw = when {
                isOverseas -> placeLocation.ifBlank { title }
                placeLocation.isBlank() -> "$defaultRegion, 한국"
                else -> "$placeLocation ($defaultRegion, 한국)"
            }

            val careerNode = firstPos.path("jobPositionCareer")
            val careerType = careerNode.path("careerType").asText("").trim().takeIf(String::isNotEmpty)
            val careerFrom = careerNode.path("careerFrom").takeIf { it.isInt }?.asInt()
            val careerTo = careerNode.path("careerTo").takeIf { it.isInt }?.asInt()

            FetchedTechJob(
                externalId = openingId,
                title = title,
                department = department,
                locationRaw = locationRaw,
                applyUrl = "https://$host/ko/o/$openingId",
                publishedAt = null,
                careerType = careerType,
                careerFrom = careerFrom,
                careerTo = careerTo,
            )
        }
    }

    /**
     * 자사 채용 페이지 HTML에 그리팅 개별 공고 링크(`https://<company>.career.greetinghr.com/ko/o/{id}`)가
     * 직접 렌더링되는 기업(예: 오늘의집)의 공고 목록을 추출합니다.
     */
    internal fun parseGreetingLinksHtml(
        html: String,
        defaultRegion: String,
    ): List<FetchedTechJob> {
        val seenIds = mutableSetOf<String>()
        val results = mutableListOf<FetchedTechJob>()
        val anchors = Jsoup.parse(html).select("a[href*=\"career.greetinghr.com/ko/o/\"]")
        for (anchor in anchors) {
            val href = anchor.attr("abs:href").ifBlank { anchor.attr("href") }.trim()
            val idMatch = GREETING_OPENING_ID_REGEX.find(href) ?: continue
            val externalId = idMatch.groupValues[1]
            if (!seenIds.add(externalId)) continue

            val title = anchor.text().replace(Regex("\\s+"), " ").trim()
            if (title.isBlank()) continue

            results.add(
                FetchedTechJob(
                    externalId = externalId,
                    title = title,
                    department = "",
                    locationRaw = "$defaultRegion, 한국",
                    applyUrl = href,
                    publishedAt = null,
                )
            )
        }
        return results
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

    override fun fetchJobDescription(applyUrl: String): String {
        if (applyUrl.isBlank()) return ""
        return try {
            val html = client.get()
                .uri(applyUrl)
                .retrieve()
                .body(ByteArray::class.java)
                ?.toString(Charsets.UTF_8)
                ?: return ""
            extractReadableJobText(html)
        } catch (ex: Exception) {
            log.debug("Failed to fetch JD detail from {}: {}", applyUrl, ex.message)
            ""
        }
    }

    internal fun extractReadableJobText(html: String): String {
        val doc = Jsoup.parse(html)
        // 그리팅 상세 페이지는 __NEXT_DATA__ JSON에 JD 본문(opening.description / info 등)이 들어 있습니다.
        val nextData = doc.selectFirst("script#__NEXT_DATA__")?.data()
        if (!nextData.isNullOrBlank()) {
            val extracted = runCatching {
                val root = objectMapper.readTree(nextData)
                val queries = root.path("props").path("pageProps").path("dehydratedState").path("queries")
                if (queries.isArray) {
                    val buf = StringBuilder()
                    for (q in queries) {
                        val data = q.path("state").path("data")
                        val desc = data.path("description").asText("").trim()
                        if (desc.isNotBlank()) buf.appendLine(stripHtml(desc))
                        val info = data.path("openingJobPosition").path("info").asText("").trim()
                        if (info.isNotBlank()) buf.appendLine(stripHtml(info))
                    }
                    buf.toString().trim()
                } else {
                    ""
                }
            }.getOrDefault("")
            if (extracted.length >= 40) {
                return extracted.take(MAX_JD_SNIPPET_CHARS)
            }
        }
        doc.select("script, style, nav, header, footer").remove()
        return doc.body().text().replace(WHITESPACE_REGEX, " ").trim().take(MAX_JD_SNIPPET_CHARS)
    }

    private fun stripHtml(raw: String): String {
        if (raw.isBlank()) return ""
        val bounded = raw.take(MAX_RAW_HTML_CHARS)
        // Greenhouse API는 HTML 엔티티(&lt;p&gt; 등)로 한 번 이스케이프해 반환하므로 2단계로 텍스트만 추출합니다.
        val decoded = Jsoup.parse(bounded).text()
        val text = if (decoded.contains('<') && decoded.contains('>')) {
            Jsoup.parse(decoded).text()
        } else {
            decoded
        }
        return text.replace(WHITESPACE_REGEX, " ").trim().take(MAX_JD_SNIPPET_CHARS)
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
        private const val MAX_JD_SNIPPET_CHARS = 4_000
        private const val MAX_RAW_HTML_CHARS = 60_000
        private val WHITESPACE_REGEX = Regex("\\s+")
        private val GREETING_OPENING_ID_REGEX = Regex("/ko/o/(\\d+)")
        private val OVERSEAS_LOCATION_KEYWORDS = listOf(
            "독일",
            "베를린",
            "미국",
            "일본",
            "도쿄",
            "싱가포르",
            "유럽",
            "gmbh",
            "berlin",
            "tokyo",
            "japan",
            "usa",
            "united states",
            "america",
            "[us]",
            "[jp]",
            "[eu]",
        )
    }
}
