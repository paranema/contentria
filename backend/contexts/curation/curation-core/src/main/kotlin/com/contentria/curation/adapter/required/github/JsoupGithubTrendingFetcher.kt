package com.contentria.curation.adapter.required.github

import com.contentria.curation.application.required.FetchedTrendingRepo
import com.contentria.curation.application.required.GithubTrendingFetcher
import com.contentria.curation.config.CurationProperties
import org.jsoup.Jsoup
import org.springframework.stereotype.Component

/**
 * GitHub Trending 일간 페이지 HTML을 Jsoup으로 파싱해 순위 목록을 추출하는 어댑터입니다.
 */
@Component
class JsoupGithubTrendingFetcher(
    private val properties: CurationProperties,
) : GithubTrendingFetcher {

    override fun fetchDailyTrending(): List<FetchedTrendingRepo> {
        val html = Jsoup.connect(properties.github.trendingUrl)
            .userAgent(USER_AGENT)
            .timeout(TIMEOUT_MS)
            .get()
            .html()
        return parseHtml(html)
    }

    internal fun parseHtml(html: String): List<FetchedTrendingRepo> {
        val doc = Jsoup.parse(html)
        val rows = doc.select("article.Box-row")
        val results = mutableListOf<FetchedTrendingRepo>()

        for (row in rows) {
            val href = row.selectFirst("h2 a")?.attr("href")?.trim()?.removePrefix("/") ?: continue
            val parts = href.split('/').filter(String::isNotBlank)
            if (parts.size < 2) continue
            val fullName = "${parts[0]}/${parts[1]}"
            val repoUrl = "https://github.com/$fullName"

            val description = row.selectFirst("p")?.text()?.trim()?.takeIf(String::isNotEmpty)
            val language = row.selectFirst("span[itemprop=programmingLanguage]")?.text()?.trim()?.takeIf(String::isNotEmpty)

            val totalStars = parseNumber(row.selectFirst("a[href$=/stargazers]")?.text())
            val forks = parseNumber(row.selectFirst("a[href$=/forks]")?.text())
            val starsTodayText = row.select("span")
                .firstOrNull { it.text().contains("stars today", ignoreCase = true) }
                ?.text()
            val starsToday = parseNumber(starsTodayText)

            results += FetchedTrendingRepo(
                rank = results.size + 1,
                repoFullName = fullName,
                repoUrl = repoUrl,
                description = description,
                language = language,
                totalStars = totalStars,
                starsToday = starsToday,
                forks = forks,
            )
        }
        return results
    }

    private fun parseNumber(raw: String?): Int {
        if (raw.isNullOrBlank()) return 0
        val digits = NUMBER_REGEX.find(raw)?.value?.replace(",", "") ?: return 0
        return digits.toIntOrNull() ?: 0
    }

    companion object {
        private const val TIMEOUT_MS = 15_000
        private const val USER_AGENT = "Contentria-Curation-Bot/1.0 (+https://www.contentria.com)"
        private val NUMBER_REGEX = Regex("\\d[\\d,]*")
    }
}
