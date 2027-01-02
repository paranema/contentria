package com.contentria.curation.adapter.required.policy

import com.contentria.curation.adapter.required.http.CurationHttpClients
import com.contentria.curation.application.required.FetchedPolicyNews
import com.contentria.curation.application.required.PolicyNewsFetcher
import com.contentria.curation.config.CurationProperties
import org.jsoup.Jsoup
import org.jsoup.parser.Parser
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 공공데이터포털 대한민국 정책브리핑 정책뉴스 OpenAPI(`policyNewsList2`)에서 XML 응답을 수집·파싱하는 어댑터입니다.
 * `DATA_GO_KR_SERVICE_KEY`가 비어 있으면 호출을 건너뛰고 빈 목록을 반환합니다.
 */
@Component
class DataGoKrPolicyNewsFetcher(
    private val properties: CurationProperties,
) : PolicyNewsFetcher {

    private val log = LoggerFactory.getLogger(javaClass)

    private val client: RestClient = CurationHttpClients.restClientBuilder(
        connectTimeout = Duration.ofSeconds(10),
        readTimeout = Duration.ofSeconds(20),
    )
        .defaultHeader(HttpHeaders.USER_AGENT, USER_AGENT)
        .build()

    override fun fetchRecentPolicyNews(
        startDate: LocalDate,
        endDate: LocalDate,
        limit: Int,
    ): List<FetchedPolicyNews> {
        val rawKey = properties.policyNews.apiKey.trim()
        if (rawKey.isBlank()) {
            log.info("DATA_GO_KR_SERVICE_KEY is blank; skipping policy news collection.")
            return emptyList()
        }

        // 공공데이터포털 인증키는 이미 인코딩된 값(%)과 원본 값이 혼재하므로 이중 인코딩을 방지합니다.
        val encodedKey = if (rawKey.contains('%')) rawKey else URLEncoder.encode(rawKey, StandardCharsets.UTF_8)
        val baseUrl = properties.policyNews.baseUrl.trimEnd('/')
        val requestUri = URI.create(
            "$baseUrl/policyNewsList2?serviceKey=$encodedKey" +
                "&startDate=${startDate.format(PARAM_DATE_FORMAT)}" +
                "&endDate=${endDate.format(PARAM_DATE_FORMAT)}"
        )

        val xml = client.get()
            .uri(requestUri)
            .retrieve()
            .body(String::class.java)
            ?: return emptyList()

        return parseXml(xml, limit)
    }

    internal fun parseXml(xml: String, limit: Int): List<FetchedPolicyNews> {
        val doc = Jsoup.parse(xml, "", Parser.xmlParser())
        val resultCode = doc.selectFirst("header > resultCode")?.text()?.trim()
        if (!resultCode.isNullOrBlank() && resultCode !in SUCCESS_RESULT_CODES) {
            val resultMsg = doc.selectFirst("header > resultMsg")?.text()?.trim().orEmpty()
            log.warn("Policy news API returned non-success resultCode={} ({})", resultCode, resultMsg)
            return emptyList()
        }

        val itemsById = linkedMapOf<String, FetchedPolicyNews>()
        for (node in doc.select("NewsItem")) {
            val status = node.selectFirst("ContentsStatus")?.text()?.trim()
            if (status.equals("D", ignoreCase = true)) continue

            val newsId = node.selectFirst("NewsItemId")?.text()?.trim().orEmpty()
            val title = cleanText(node.selectFirst("Title")?.text())
            if (newsId.isBlank() || title.isBlank()) continue

            val ministry = cleanText(node.selectFirst("MinisterCode")?.text())
                .ifBlank { DEFAULT_MINISTRY }
            val rawUrl = node.selectFirst("OriginalUrl")?.text()?.trim().orEmpty()
            val articleUrl = rawUrl.takeIf { it.startsWith("http://") || it.startsWith("https://") }
                ?: "$FALLBACK_VIEW_URL$newsId"

            val subTitles = listOf("SubTitle1", "SubTitle2", "SubTitle3")
                .mapNotNull { tag -> cleanText(node.selectFirst(tag)?.text()).takeIf(String::isNotBlank) }
            val bodyPlain = cleanHtml(node.selectFirst("DataContents")?.text())
            val contentSnippet = buildString {
                if (subTitles.isNotEmpty()) {
                    appendLine(subTitles.joinToString(" / "))
                }
                if (bodyPlain.isNotBlank()) {
                    append(bodyPlain)
                }
            }.trim().take(MAX_SNIPPET_CHARS).takeIf(String::isNotBlank)

            val publishedAt = parseApproveDate(node.selectFirst("ApproveDate")?.text()?.trim())

            itemsById[newsId] = FetchedPolicyNews(
                newsId = newsId,
                title = title,
                ministry = ministry,
                articleUrl = articleUrl,
                contentSnippet = contentSnippet,
                publishedAt = publishedAt,
            )
        }

        return itemsById.values
            .sortedByDescending { it.publishedAt ?: Instant.EPOCH }
            .take(limit)
    }

    private fun cleanHtml(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return Jsoup.parse(raw).text().replace(WHITESPACE_REGEX, " ").trim()
    }

    private fun cleanText(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return Jsoup.parse(raw).text().replace(WHITESPACE_REGEX, " ").trim()
    }

    private fun parseApproveDate(raw: String?): Instant? {
        if (raw.isNullOrBlank()) return null
        for (formatter in APPROVE_DATE_FORMATS) {
            try {
                return LocalDateTime.parse(raw, formatter).atZone(SEOUL_ZONE).toInstant()
            } catch (_: Exception) {
                // 다음 포맷 시도
            }
        }
        return null
    }

    companion object {
        private val SUCCESS_RESULT_CODES = setOf("0", "00")
        private const val USER_AGENT = "ContentriaCurationBot/1.0 (+https://www.contentria.com)"
        private const val DEFAULT_MINISTRY = "대한민국 정부"
        private const val FALLBACK_VIEW_URL = "https://www.korea.kr/news/policyNewsView.do?newsId="
        private const val MAX_SNIPPET_CHARS = 2_000
        private val WHITESPACE_REGEX = Regex("\\s+")
        private val SEOUL_ZONE: ZoneId = ZoneId.of("Asia/Seoul")
        private val PARAM_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd")
        private val APPROVE_DATE_FORMATS: List<DateTimeFormatter> = listOf(
            DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss"),
        )
    }
}
