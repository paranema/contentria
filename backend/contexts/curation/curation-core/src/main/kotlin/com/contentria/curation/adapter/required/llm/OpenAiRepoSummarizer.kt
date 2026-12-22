package com.contentria.curation.adapter.required.llm

import com.contentria.curation.application.required.RepoSummarizer
import com.contentria.curation.application.required.RepoSummaryResult
import com.contentria.curation.application.required.RepoSummaryTarget
import com.contentria.curation.config.CurationProperties
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import tools.jackson.databind.ObjectMapper

/**
 * OpenAI 호환 Chat Completions API를 호출해 GitHub 저장소를 한국어 2~3줄로 요약하는 어댑터입니다.
 * `OPENAI_API_KEY`가 비어 있으면 요약 호출을 건너뛰고 null을 반환해 로컬·테스트 환경에서 안전하게 동작합니다.
 */
@Component
class OpenAiRepoSummarizer(
    private val properties: CurationProperties,
    private val objectMapper: ObjectMapper,
) : RepoSummarizer {

    private val log = LoggerFactory.getLogger(javaClass)

    private val client: RestClient by lazy {
        RestClient.builder()
            .baseUrl(properties.llm.baseUrl.trimEnd('/'))
            .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer ${properties.llm.apiKey}")
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .build()
    }

    override fun summarize(target: RepoSummaryTarget): RepoSummaryResult? {
        if (properties.llm.apiKey.isBlank()) {
            return null
        }

        val userPrompt = buildString {
            appendLine("저장소: ${target.repoFullName}")
            if (!target.language.isNullOrBlank()) appendLine("주 언어: ${target.language}")
            if (!target.description.isNullOrBlank()) appendLine("소개: ${target.description}")
            if (!target.readmeSnippet.isNullOrBlank()) {
                appendLine("README 발췌:")
                appendLine(target.readmeSnippet)
            }
        }

        val requestBody = mapOf(
            "model" to properties.llm.model,
            "temperature" to 0.2,
            "response_format" to mapOf("type" to "json_object"),
            "messages" to listOf(
                mapOf("role" to "system", "content" to SYSTEM_PROMPT),
                mapOf("role" to "user", "content" to userPrompt),
            ),
        )

        val responseBody = client.post()
            .uri("/chat/completions")
            .body(requestBody)
            .retrieve()
            .body(String::class.java)
            ?: return null

        return parseCompletionJson(responseBody)
    }

    internal fun parseCompletionJson(responseBody: String): RepoSummaryResult? {
        return try {
            val root = objectMapper.readTree(responseBody)
            val content = root.path("choices").path(0).path("message").path("content").asText("")
            if (content.isBlank()) return null

            val payload = objectMapper.readTree(content)
            val summaryKo = payload.path("summaryKo").asText("").trim()
            if (summaryKo.isBlank()) return null

            val tagsNode = payload.path("tags")
            val tags = if (tagsNode.isArray) {
                tagsNode.mapNotNull { it.asText("").trim().takeIf(String::isNotEmpty) }.take(3)
            } else {
                emptyList()
            }
            RepoSummaryResult(summaryKo = summaryKo, tags = tags)
        } catch (ex: Exception) {
            log.warn("Failed to parse LLM summary response: {}", ex.message)
            null
        }
    }

    companion object {
        private val SYSTEM_PROMPT = """
            당신은 개발자용 오픈소스 큐레이션 에디터입니다.
            주어진 GitHub 저장소 정보를 바탕으로 다음 JSON 객체만 응답하세요.
            {
              "summaryKo": "한국어로 2~3문장(120~200자)의 간결하고 객관적인 소개. 무엇을 하는 프로젝트인지와 핵심 특징을 담습니다.",
              "tags": ["핵심키워드1", "핵심키워드2", "핵심키워드3"]
            }
            규칙:
            - 과장된 수식어나 감탄사 없이 담백하게 작성합니다.
            - tags는 2~3개의 짧은 한국어 또는 영문 기술 키워드로 작성합니다.
        """.trimIndent()
    }
}
