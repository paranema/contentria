package com.contentria.curation.adapter.required.llm

import com.contentria.curation.application.required.PolicyNewsSummarizer
import com.contentria.curation.application.required.PolicyNewsSummaryResult
import com.contentria.curation.application.required.PolicyNewsSummaryTarget
import com.contentria.curation.domain.PolicyNewsEntry
import org.springframework.stereotype.Component
import tools.jackson.databind.JsonNode

/**
 * 대한민국 정책브리핑 공식 발표 내용을 중립적·객관적 2~3줄 핵심 요약과 분야 카테고리로 정리하는 어댑터입니다.
 */
@Component
class OpenAiPolicyNewsSummarizer(
    private val chatClient: OpenAiChatClient,
) : PolicyNewsSummarizer {

    override fun summarize(target: PolicyNewsSummaryTarget): PolicyNewsSummaryResult? {
        if (!chatClient.isEnabled()) {
            return null
        }

        val userPrompt = buildString {
            appendLine("제목: ${target.title}")
            appendLine("담당 부처: ${target.ministry}")
            if (!target.contentSnippet.isNullOrBlank()) {
                appendLine("발표 내용 발췌:")
                appendLine(target.contentSnippet)
            }
        }

        val payload = chatClient.completeJson(SYSTEM_PROMPT, userPrompt) ?: return null
        return parsePayload(payload)
    }

    internal fun parsePayload(payload: JsonNode): PolicyNewsSummaryResult? {
        val summaryKo = payload.path("summaryKo").asText("").trim()
        if (summaryKo.isBlank()) return null

        val category = PolicyNewsEntry.normalizeCategory(payload.path("category").asText(""))
        val tagsNode = payload.path("tags")
        val tags = if (tagsNode.isArray) {
            tagsNode.mapNotNull { it.asText("").trim().takeIf(String::isNotEmpty) }.take(3)
        } else {
            emptyList()
        }

        return PolicyNewsSummaryResult(
            summaryKo = summaryKo,
            category = category,
            tags = tags,
        )
    }

    companion object {
        private val SYSTEM_PROMPT = """
            당신은 정부 정책 발표를 일반 국민이 이해하기 쉽게 정리하는 중립적 정책 에디터입니다.
            주어진 공식 발표 자료를 바탕으로 다음 JSON 객체만 응답하세요.
            {
              "summaryKo": "한국어로 2~3문장(110~190자)의 객관적 핵심 요약. 대상, 변경·지원 내용, 시행 시기를 중심으로 알기 쉽게 정리합니다.",
              "category": "경제 | 금융 | 복지 | 주거 | 교육 | IT | 외교 | 행정 중 정확히 1개",
              "tags": ["핵심키워드1", "핵심키워드2", "핵심키워드3"]
            }
            규칙:
            - 모든 문장은 반드시 자연스러운 한국어 경어체(합쇼체, "~합니다 / ~입니다")로 통일합니다. 해라체("~다 / ~한다")를 사용하지 않습니다.
            - 정당·정치인에 대한 평가, 찬반 논평, 홍보성 미사여구를 일절 배제하고 발표된 사실만 담백하게 작성합니다.
            - 주어진 자료에 없는 수치나 일정은 추측해 지어내지 않습니다.
            - tags는 2~3개의 짧은 한국어 핵심 정책 키워드로 작성합니다.
        """.trimIndent()
    }
}
