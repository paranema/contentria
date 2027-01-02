package com.contentria.curation.adapter.required.llm

import com.contentria.curation.adapter.required.http.CurationHttpClients
import com.contentria.curation.config.CurationProperties
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import tools.jackson.databind.JsonNode
import tools.jackson.databind.ObjectMapper
import java.time.Duration

/**
 * OpenAI 호환 Chat Completions API(`/chat/completions`) 호출과 JSON 응답 파싱을 공통 처리하는 클라이언트입니다.
 * `OPENAI_API_KEY`가 비어 있으면 호출을 건너뛰고 null을 반환합니다.
 */
@Component
class OpenAiChatClient(
    private val properties: CurationProperties,
    private val objectMapper: ObjectMapper,
) {

    private val log = LoggerFactory.getLogger(javaClass)

    private val client: RestClient by lazy {
        CurationHttpClients.restClientBuilder(
            connectTimeout = CONNECT_TIMEOUT,
            readTimeout = READ_TIMEOUT,
        )
            .baseUrl(properties.llm.baseUrl.trimEnd('/'))
            .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer ${properties.llm.apiKey}")
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .build()
    }

    fun isEnabled(): Boolean = properties.llm.apiKey.isNotBlank()

    fun completeJson(systemPrompt: String, userPrompt: String): JsonNode? {
        if (!isEnabled()) {
            return null
        }

        val requestBody = mapOf(
            "model" to properties.llm.model,
            "response_format" to mapOf("type" to "json_object"),
            "messages" to listOf(
                mapOf("role" to "system", "content" to systemPrompt),
                mapOf("role" to "user", "content" to userPrompt),
            ),
        )

        val responseBody = client.post()
            .uri("/chat/completions")
            .body(requestBody)
            .retrieve()
            .body(ByteArray::class.java)
            ?.toString(Charsets.UTF_8)
            ?: return null

        return parseContentNode(responseBody)
    }

    internal fun parseContentNode(responseBody: String): JsonNode? =
        try {
            val root = objectMapper.readTree(responseBody)
            val content = root.path("choices").path(0).path("message").path("content").asText("")
            if (content.isBlank()) return null
            objectMapper.readTree(content)
        } catch (ex: Exception) {
            log.warn("Failed to parse OpenAI chat completion JSON payload: {}", ex.message)
            null
        }

    companion object {
        private val CONNECT_TIMEOUT: Duration = Duration.ofSeconds(10)
        private val READ_TIMEOUT: Duration = Duration.ofSeconds(60)
    }
}
