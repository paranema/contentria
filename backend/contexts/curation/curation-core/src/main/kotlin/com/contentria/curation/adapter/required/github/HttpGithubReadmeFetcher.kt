package com.contentria.curation.adapter.required.github

import com.contentria.curation.adapter.required.http.CurationHttpClients
import com.contentria.curation.application.required.GithubReadmeFetcher
import com.contentria.curation.config.CurationProperties
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import java.time.Duration

/**
 * GitHub 공식 README API(`application/vnd.github.raw+json`)로 저장소 README 원문을 조회해
 * 요약에 필요한 앞부분만 잘라 반환하는 어댑터입니다.
 */
@Component
class HttpGithubReadmeFetcher(
    private val properties: CurationProperties,
) : GithubReadmeFetcher {

    private val log = LoggerFactory.getLogger(javaClass)

    private val client: RestClient = CurationHttpClients.restClientBuilder(
        connectTimeout = Duration.ofSeconds(5),
        readTimeout = Duration.ofSeconds(15),
    )
        .baseUrl(properties.github.apiBaseUrl)
        .defaultHeader(HttpHeaders.USER_AGENT, "Contentria-Curation-Bot/1.0")
        .defaultHeader(HttpHeaders.ACCEPT, "application/vnd.github.raw+json")
        .defaultHeader("X-GitHub-Api-Version", "2022-11-28")
        .also { builder ->
            if (properties.github.token.isNotBlank()) {
                builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer ${properties.github.token}")
            }
        }
        .build()

    override fun fetchReadmeSnippet(repoFullName: String, maxChars: Int): String? {
        return try {
            val raw = client.get()
                .uri("/repos/$repoFullName/readme")
                .retrieve()
                .body(String::class.java)
                ?.trim()
                ?.takeIf(String::isNotEmpty)
                ?: return null

            if (raw.length <= maxChars) raw else raw.substring(0, maxChars)
        } catch (ex: Exception) {
            log.debug("README fetch skipped for {}: {}", repoFullName, ex.message)
            null
        }
    }
}
