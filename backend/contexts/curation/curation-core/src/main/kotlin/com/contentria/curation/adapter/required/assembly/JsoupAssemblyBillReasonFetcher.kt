package com.contentria.curation.adapter.required.assembly

import com.contentria.curation.application.required.AssemblyBillReasonFetcher
import org.jsoup.Jsoup
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

/**
 * 국회 의안정보시스템 상세 페이지에서 `제안이유 및 주요내용` 영역만 짧은 타임아웃으로 보조 발췌합니다.
 * 조회가 실패하거나 타임아웃이 나도 null을 반환해 배치 실행을 중단시키지 않습니다.
 */
@Component
class JsoupAssemblyBillReasonFetcher : AssemblyBillReasonFetcher {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun fetchReasonSnippet(detailUrl: String): String? =
        try {
            val doc = Jsoup.connect(detailUrl)
                .userAgent(USER_AGENT)
                .timeout(TIMEOUT_MS)
                .maxBodySize(MAX_BODY_BYTES)
                .followRedirects(true)
                .get()

            val summaryText = doc.selectFirst("#summaryContentDiv")?.text()
                ?: doc.selectFirst(".textType02")?.text()
                ?: ""

            summaryText
                .replace(WHITESPACE_REGEX, " ")
                .trim()
                .take(MAX_SNIPPET_CHARS)
                .takeIf(String::isNotBlank)
        } catch (ex: Exception) {
            log.debug("Skipped bill reason fetch for {}: {}", detailUrl, ex.message)
            null
        }

    companion object {
        private const val USER_AGENT = "ContentriaCurationBot/1.0 (+https://www.contentria.com)"
        private const val TIMEOUT_MS = 4_000
        private const val MAX_BODY_BYTES = 512 * 1024
        private const val MAX_SNIPPET_CHARS = 2_000
        private val WHITESPACE_REGEX = Regex("\\s+")
    }
}
