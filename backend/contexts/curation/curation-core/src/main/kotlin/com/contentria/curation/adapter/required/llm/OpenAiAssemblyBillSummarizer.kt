package com.contentria.curation.adapter.required.llm

import com.contentria.curation.application.required.AssemblyBillSummarizer
import com.contentria.curation.application.required.AssemblyBillSummaryResult
import com.contentria.curation.application.required.AssemblyBillSummaryTarget
import com.contentria.curation.config.CurationProperties
import com.contentria.curation.domain.AssemblyBillEntry
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import tools.jackson.databind.ObjectMapper

/**
 * 국회 발의 법률안을 일반 국민이 이해하기 쉬운 중립적 2~3줄 요약과 분야 카테고리로 정리하는 어댑터입니다.
 */
@Component
class OpenAiAssemblyBillSummarizer(
    private val properties: CurationProperties,
    private val objectMapper: ObjectMapper,
) : AssemblyBillSummarizer {

    private val log = LoggerFactory.getLogger(javaClass)

    private val client: RestClient by lazy {
        RestClient.builder()
            .baseUrl(properties.llm.baseUrl.trimEnd('/'))
            .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer ${properties.llm.apiKey}")
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .build()
    }

    override fun summarize(target: AssemblyBillSummaryTarget): AssemblyBillSummaryResult? {
        if (properties.llm.apiKey.isBlank()) {
            return null
        }

        val userPrompt = buildString {
            appendLine("법률안명: ${target.billName}")
            appendLine("제안자: ${target.proposer}")
            appendLine("소관위원회: ${target.committee}")
            if (!target.reasonSnippet.isNullOrBlank()) {
                appendLine("제안이유 및 주요내용 발췌:")
                appendLine(target.reasonSnippet)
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

    internal fun parseCompletionJson(responseBody: String): AssemblyBillSummaryResult? =
        try {
            val root = objectMapper.readTree(responseBody)
            val content = root.path("choices").path(0).path("message").path("content").asText("")
            if (content.isBlank()) return null

            val payload = objectMapper.readTree(content)
            val summaryKo = payload.path("summaryKo").asText("").trim()
            if (summaryKo.isBlank()) return null

            val easyTitle = payload.path("easyTitle").asText("").trim().takeIf(String::isNotEmpty)
            val category = AssemblyBillEntry.normalizeCategory(payload.path("category").asText(""))
            val tagsNode = payload.path("tags")
            val tags = if (tagsNode.isArray) {
                tagsNode.mapNotNull { it.asText("").trim().takeIf(String::isNotEmpty) }.take(3)
            } else {
                emptyList()
            }

            AssemblyBillSummaryResult(
                easyTitle = easyTitle,
                summaryKo = summaryKo,
                category = category,
                tags = tags,
            )
        } catch (ex: Exception) {
            log.warn("Failed to parse LLM assembly bill summary response: {}", ex.message)
            null
        }

    companion object {
        private val SYSTEM_PROMPT = """
            당신은 국회 발의 법률안을 일반 시민이 이해하기 쉽게 정리하는 중립적 입법 정보 에디터입니다.
            주어진 법률안 정보를 바탕으로 다음 JSON 객체만 응답하세요.
            {
              "easyTitle": "일반 국민이 바로 이해할 수 있는 핵심 변경 내용 중심의 한 줄 제목(20~42자, 마침표 없이 간결한 명사형 종결). 제안이유 및 주요내용 발췌가 없는 경우에는 빈 문자열(\"\")로 둡니다.",
              "summaryKo": "한국어로 2~3문장(110~190자)의 객관적 요약. 어떤 배경에서 발의되었고 통과되면 무엇이 달라지는지를 일상 용어로 알기 쉽게 설명합니다.",
              "category": "경제 | 금융 | 복지 | 주거 | 교육 | IT | 외교 | 행정 중 정확히 1개",
              "tags": ["핵심키워드1", "핵심키워드2", "핵심키워드3"]
            }
            규칙:
            - summaryKo의 모든 문장은 반드시 자연스러운 한국어 경어체(합쇼체, "~합니다 / ~입니다")로 통일합니다. 해라체("~다 / ~한다")를 사용하지 않습니다.
            - 발의 의원이나 정당에 대한 평가, 찬반 논평, 정치적 의도 추측을 일절 배제하고 객관적 개정 내용만 담백하게 작성합니다.
            - 주어진 정보에 없는 조항이나 수치를 추측해 지어내지 않습니다.
            - easyTitle에는 "일부개정법률안" 같은 딱딱한 공식 명칭을 그대로 반복하지 말고, 핵심 변화가 드러나게 작성합니다.
            - 제안이유 및 주요내용 발췌가 없는 경우에는 easyTitle을 빈 문자열("")로 두고, summaryKo에서도 "제공된 정보에는 ~가 없어 확인할 수 없습니다" 같은 메타 표현을 쓰지 말고 어떤 법령의 개정안인지만 1~2문장으로 간결하게 안내합니다.
            - tags는 2~3개의 짧은 한국어 입법·정책 키워드로 작성합니다.
        """.trimIndent()
    }
}
