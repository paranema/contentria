package com.contentria.curation.adapter.required.hackernews

import com.contentria.curation.adapter.required.http.CurationHttpClients
import com.contentria.curation.application.required.FetchedHackerNewsStory
import com.contentria.curation.application.required.HackerNewsFetcher
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import tools.jackson.databind.ObjectMapper
import java.net.URI
import java.time.Duration
import java.time.Instant

/**
 * Hacker News(Y Combinator) 공식 무료 Firebase REST API에서 일간 상위 개발 스토리를 수집합니다.
 * API 키가 필요 없으며, `type == "story"`이고 삭제·숨김이 아닌 항목을 순위대로 선별합니다.
 */
@Component
class HttpHackerNewsFetcher(
    private val objectMapper: ObjectMapper,
) : HackerNewsFetcher {

    private val log = LoggerFactory.getLogger(javaClass)

    private val client: RestClient = CurationHttpClients.restClientBuilder(
        connectTimeout = Duration.ofSeconds(5),
        readTimeout = Duration.ofSeconds(15),
    )
        .baseUrl(BASE_URL)
        .defaultHeader(HttpHeaders.USER_AGENT, USER_AGENT)
        .build()

    override fun fetchTopStories(limit: Int): List<FetchedHackerNewsStory> {
        val rawIds = client.get()
            .uri("/v0/topstories.json")
            .retrieve()
            .body(String::class.java)
            ?: return emptyList()

        val idNodes = objectMapper.readTree(rawIds)
        if (!idNodes.isArray) return emptyList()

        val candidateIds = idNodes.asSequence()
            .map { it.asLong(-1L) }
            .filter { it > 0L }
            .take(limit * CANDIDATE_MULTIPLIER)
            .toList()

        val results = mutableListOf<FetchedHackerNewsStory>()
        for (itemId in candidateIds) {
            if (results.size >= limit) break
            val story = fetchItemSafely(itemId, rank = results.size + 1) ?: continue
            results.add(story)
        }
        return results
    }

    private fun fetchItemSafely(itemId: Long, rank: Int): FetchedHackerNewsStory? =
        try {
            val raw = client.get()
                .uri("/v0/item/{id}.json", itemId)
                .retrieve()
                .body(String::class.java)
                ?: return null
            parseStoryJson(raw, rank)
        } catch (ex: Exception) {
            log.warn("Failed to fetch Hacker News item {}: {}", itemId, ex.message)
            null
        }

    internal fun parseStoryJson(rawJson: String, rank: Int): FetchedHackerNewsStory? {
        val node = objectMapper.readTree(rawJson)
        if (!node.isObject) return null
        if (node.path("type").asText("") != "story") return null
        if (node.path("deleted").asBoolean(false) || node.path("dead").asBoolean(false)) return null

        val id = node.path("id").asLong(-1L)
        val title = node.path("title").asText("").trim()
        if (id <= 0L || title.isBlank()) return null

        val hnUrl = "$HN_ITEM_BASE_URL$id"
        val rawUrl = node.path("url").asText("").trim()
        val articleUrl = rawUrl.takeIf { it.startsWith("http://") || it.startsWith("https://") } ?: hnUrl
        val sourceDomain = extractDomain(articleUrl)
        val score = node.path("score").asInt(0).coerceAtLeast(0)
        val commentCount = node.path("descendants").asInt(0).coerceAtLeast(0)
        val epochSeconds = node.path("time").asLong(0L)
        val postedAt = epochSeconds.takeIf { it > 0L }?.let(Instant::ofEpochSecond)

        return FetchedHackerNewsStory(
            rank = rank,
            hnItemId = id,
            titleEn = title,
            articleUrl = articleUrl,
            sourceDomain = sourceDomain,
            hnUrl = hnUrl,
            score = score,
            commentCount = commentCount,
            postedAt = postedAt,
        )
    }

    internal fun extractDomain(url: String): String =
        try {
            val host = URI.create(url).host?.lowercase() ?: HN_HOST
            host.removePrefix("www.")
        } catch (_: Exception) {
            HN_HOST
        }

    companion object {
        private const val BASE_URL = "https://hacker-news.firebaseio.com"
        private const val HN_HOST = "news.ycombinator.com"
        private const val HN_ITEM_BASE_URL = "https://news.ycombinator.com/item?id="
        private const val USER_AGENT = "ContentriaCurationBot/1.0 (+https://www.contentria.com)"
        private const val CANDIDATE_MULTIPLIER = 2
    }
}
