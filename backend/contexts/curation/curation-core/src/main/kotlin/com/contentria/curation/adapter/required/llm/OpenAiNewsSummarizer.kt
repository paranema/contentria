package com.contentria.curation.adapter.required.llm

import com.contentria.curation.application.required.NewsSummarizer
import com.contentria.curation.application.required.NewsSummaryResult
import com.contentria.curation.application.required.NewsSummaryTarget
import com.contentria.curation.config.CurationProperties
import com.contentria.curation.domain.HackerNewsEntry
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import tools.jackson.databind.ObjectMapper

/**
 * OpenAI 호환 Chat Completions API를 호출해 영문 개발 뉴스를 한국어 제목·2~3줄 요약·카테고리·태그로 정리합니다.
 * `OPENAI_API_KEY`가 비어 있으면 호출을 건너뛰고 null을 반환합니다.
 */
@Component
class OpenAiNewsSummarizer(
    private val properties: CurationProperties,
    private val objectMapper: ObjectMapper,
) : NewsSummarizer {

    private val log = LoggerFactory.getLogger(javaClass)

    private val client: RestClient by lazy {
        RestClient.builder()
            .baseUrl(properties.llm.baseUrl.trimEnd('/'))
            .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer ${properties.llm.apiKey}")
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .build()
    }

    override fun summarize(target: NewsSummaryTarget): NewsSummaryResult? {
        if (properties.llm.apiKey.isBlank()) {
            return null
        }

        val userPrompt = buildString {
            appendLine("원문 제목: ${target.titleEn}")
            appendLine("출처 도메인: ${target.sourceDomain}")
            if (!target.metaDescription.isNullOrBlank()) {
                appendLine("공개 메타 설명: ${target.metaDescription}")
            }
        }

        val requestBody = mapOf(
            "model" to properties.llm.model,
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

    internal fun parseCompletionJson(responseBody: String): NewsSummaryResult? =
        try {
            val root = objectMapper.readTree(responseBody)
            val content = root.path("choices").path(0).path("message").path("content").asText("")
            if (content.isBlank()) return null

            val payload = objectMapper.readTree(content)
            val titleKo = payload.path("titleKo").asText("").trim()
            val summaryKo = payload.path("summaryKo").asText("").trim()
            if (titleKo.isBlank() || summaryKo.isBlank()) return null

            val category = HackerNewsEntry.normalizeCategory(payload.path("category").asText(""))
            val tagsNode = payload.path("tags")
            val tags = if (tagsNode.isArray) {
                tagsNode.mapNotNull { it.asText("").trim().takeIf(String::isNotEmpty) }.take(3)
            } else {
                emptyList()
            }

            NewsSummaryResult(
                titleKo = titleKo,
                summaryKo = summaryKo,
                category = category,
                tags = tags,
            )
        } catch (ex: Exception) {
            log.warn("Failed to parse LLM news summary response: {}", ex.message)
            null
        }

    companion object {
        private val SYSTEM_PROMPT = """
            당신은 개발자용 기술 뉴스 큐레이션 에디터입니다.
            주어진 영문 개발 뉴스 정보를 바탕으로 다음 JSON 객체만 응답하세요.
            {
              "titleKo": "자연스럽고 간결한 한국어 제목 (기술 고유명사는 영문 유지 가능)",
              "summaryKo": "한국어로 2~3문장(110~190자)의 객관적 요약. 핵심 내용과 개발자에게 의미 있는 포인트를 담습니다.",
              "category": "AI | 백엔드 | 프론트엔드 | 인프라 | 보안 | 개발문화 | 기타 중 정확히 1개",
              "tags": ["핵심키워드1", "핵심키워드2", "핵심키워드3"]
            }
            규칙:
            - 모든 문장은 반드시 자연스러운 한국어 경어체(합쇼체, "~합니다 / ~입니다")로 작성합니다. 해라체("~다 / ~됐다 / ~한다")를 사용하지 않습니다.
            - "~로 소개됐다", "~라고 설명한다", 수동태 남용, 불필요한 영문 수식어 같은 영어 번역투를 피하고 한국 개발자가 자연스럽게 읽히는 문장으로 의역합니다.
            - 과장된 수식어나 감탄사 없이 담백하게 작성합니다.
            - 주어진 정보에 없는 사실은 추측해 지어내지 않습니다.
            - tags는 2~3개의 짧은 한국어 또는 영문 기술 키워드로 작성합니다.
        """.trimIndent()
    }
}
