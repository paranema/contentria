package com.contentria.curation.adapter.required.assembly

import com.contentria.curation.application.required.AssemblyBillReasonFetcher
import org.jsoup.Connection
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.net.URI

/**
 * 국회 의안정보시스템(LIKMS) 상세 페이지에서 `제안이유 및 주요내용` 영역을 짧은 타임아웃으로 보조 발췌합니다.
 * 개편된 의안상세(`billDetailPage.do`)는 탭 본문을 `/bill/bi/bill/detail/billInfo.do` POST AJAX로 조회하므로
 * 세션 쿠키와 hidden form 파라미터를 유지한 2단계 요청으로 `#prntSummary` 텍스트를 추출합니다.
 * 조회가 실패하거나 타임아웃이 나도 null을 반환해 배치 실행을 중단시키지 않습니다.
 */
@Component
class JsoupAssemblyBillReasonFetcher : AssemblyBillReasonFetcher {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun fetchReasonSnippet(detailUrl: String): String? =
        try {
            val normalizedUrl = normalizeDetailUrl(detailUrl)
            val session = Jsoup.newSession()
                .userAgent(USER_AGENT)
                .timeout(TIMEOUT_MS)
                .maxBodySize(MAX_BODY_BYTES)
                .followRedirects(true)

            val pageResponse = session.newRequest(normalizedUrl).execute()
            val pageDoc = pageResponse.parse()

            extractSummaryText(pageDoc)?.let { return it }

            val formParams = extractFormParams(pageDoc)
            if (formParams["billId"].isNullOrBlank()) {
                log.debug("No billId form param found on detail page: {}", normalizedUrl)
                return null
            }

            val billInfoUrl = resolveBillInfoUrl(pageResponse.url().toString())
            val fragmentDoc = session.newRequest(billInfoUrl)
                .method(Connection.Method.POST)
                .referrer(pageResponse.url().toString())
                .header("X-Requested-With", "XMLHttpRequest")
                .data(formParams)
                .execute()
                .parse()

            extractSummaryText(fragmentDoc)
        } catch (ex: Exception) {
            log.warn("Skipped bill reason fetch for {}: {}", detailUrl, ex.message)
            null
        }

    internal fun normalizeDetailUrl(detailUrl: String): String =
        if (detailUrl.startsWith(HTTPS_LIKMS_PREFIX, ignoreCase = true)) {
            HTTP_LIKMS_PREFIX + detailUrl.substring(HTTPS_LIKMS_PREFIX.length)
        } else {
            detailUrl
        }

    internal fun resolveBillInfoUrl(pageUrl: String): String {
        val uri = URI.create(pageUrl)
        val portPart = if (uri.port != -1) ":${uri.port}" else ""
        return "${uri.scheme}://${uri.host}$portPart$BILL_INFO_PATH"
    }

    internal fun extractFormParams(doc: Document): Map<String, String> {
        val form = doc.selectFirst("form#form") ?: return emptyMap()
        return form.select("input[name]")
            .associate { input -> input.attr("name") to input.attr("value") }
            .filterKeys(String::isNotBlank)
    }

    internal fun extractSummaryText(doc: Document): String? {
        val summaryText = doc.selectFirst("#prntSummary")?.text()
            ?: doc.selectFirst("#summaryContentDiv")?.text()
            ?: doc.selectFirst(".textType02")?.text()
            ?: ""

        return summaryText
            .replace(WHITESPACE_REGEX, " ")
            .trim()
            .take(MAX_SNIPPET_CHARS)
            .takeIf(String::isNotBlank)
    }

    companion object {
        private const val USER_AGENT =
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        private const val HTTPS_LIKMS_PREFIX = "https://likms.assembly.go.kr/"
        private const val HTTP_LIKMS_PREFIX = "http://likms.assembly.go.kr/"
        private const val BILL_INFO_PATH = "/bill/bi/bill/detail/billInfo.do"
        private const val TIMEOUT_MS = 6_000
        private const val MAX_BODY_BYTES = 2 * 1024 * 1024
        private const val MAX_SNIPPET_CHARS = 2_000
        private val WHITESPACE_REGEX = Regex("\\s+")
    }
}
