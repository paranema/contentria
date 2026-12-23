package com.contentria.curation.adapter.required.hackernews

import com.contentria.curation.application.required.ArticleMetaFetcher
import org.jsoup.Jsoup
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

/**
 * 외부 기사 URL에서 본문을 스크래핑하지 않고 공개 메타 설명(`og:description`, `meta[name=description]`)만
 * 짧은 타임아웃으로 가볍게 읽어 요약 보조 자료로 제공합니다. 실패 시 null을 반환해 배치 진행을 막지 않습니다.
 */
@Component
class JsoupArticleMetaFetcher : ArticleMetaFetcher {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun fetchMetaDescription(articleUrl: String): String? =
        try {
            val doc = Jsoup.connect(articleUrl)
                .userAgent(USER_AGENT)
                .timeout(TIMEOUT_MS)
                .maxBodySize(MAX_BODY_BYTES)
                .ignoreContentType(false)
                .followRedirects(true)
                .get()

            val ogDesc = doc.selectFirst("meta[property=og:description]")?.attr("content")?.trim()
            val metaDesc = doc.selectFirst("meta[name=description]")?.attr("content")?.trim()
            val twitterDesc = doc.selectFirst("meta[name=twitter:description]")?.attr("content")?.trim()

            listOf(ogDesc, metaDesc, twitterDesc)
                .firstOrNull { !it.isNullOrBlank() }
                ?.take(MAX_DESCRIPTION_CHARS)
        } catch (ex: Exception) {
            log.debug("Skipped meta description fetch for {}: {}", articleUrl, ex.message)
            null
        }

    companion object {
        private const val USER_AGENT = "ContentriaCurationBot/1.0 (+https://www.contentria.com)"
        private const val TIMEOUT_MS = 4_000
        private const val MAX_BODY_BYTES = 256 * 1024
        private const val MAX_DESCRIPTION_CHARS = 500
    }
}
