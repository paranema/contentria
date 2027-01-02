package com.contentria.curation.adapter.required.llm

import com.contentria.curation.application.required.RepoSummarizer
import com.contentria.curation.application.required.RepoSummaryResult
import com.contentria.curation.application.required.RepoSummaryTarget
import org.springframework.stereotype.Component
import tools.jackson.databind.JsonNode

/**
 * OpenAI 호환 Chat Completions API를 호출해 GitHub 저장소를 한국어 2~3줄로 요약하는 어댑터입니다.
 * `OPENAI_API_KEY`가 비어 있으면 요약 호출을 건너뛰고 null을 반환해 로컬·테스트 환경에서 안전하게 동작합니다.
 */
@Component
class OpenAiRepoSummarizer(
    private val chatClient: OpenAiChatClient,
) : RepoSummarizer {

    override fun summarize(target: RepoSummaryTarget): RepoSummaryResult? {
        if (!chatClient.isEnabled()) {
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

        val payload = chatClient.completeJson(SYSTEM_PROMPT, userPrompt) ?: return null
        return parsePayload(payload)
    }

    internal fun parsePayload(payload: JsonNode): RepoSummaryResult? {
        val summaryKo = payload.path("summaryKo").asText("").trim()
        if (summaryKo.isBlank()) return null

        val backgroundKo = payload.path("backgroundKo").asText("").trim().takeIf(String::isNotEmpty)
        val problemKo = payload.path("problemKo").asText("").trim().takeIf(String::isNotEmpty)
        val useCasesNode = payload.path("useCases")
        val useCases = if (useCasesNode.isArray) {
            useCasesNode.mapNotNull { it.asText("").trim().takeIf(String::isNotEmpty) }.take(3)
        } else {
            emptyList()
        }

        val tagsNode = payload.path("tags")
        val tags = if (tagsNode.isArray) {
            tagsNode.mapNotNull { it.asText("").trim().takeIf(String::isNotEmpty) }.take(3)
        } else {
            emptyList()
        }

        return RepoSummaryResult(
            summaryKo = summaryKo,
            backgroundKo = backgroundKo,
            problemKo = problemKo,
            useCases = useCases,
            tags = tags,
        )
    }

    companion object {
        private val SYSTEM_PROMPT = """
            당신은 개발자용 오픈소스 큐레이션 에디터입니다.
            주어진 GitHub 저장소 정보를 바탕으로 다음 JSON 객체만 응답하세요.
            {
              "summaryKo": "한국어로 1~2문장(90~150자)의 간결하고 객관적인 프로젝트 소개.",
              "backgroundKo": "한국어로 1~2문장(90~170자). 이 오픈소스가 등장한 기술적·생태계 배경과 맥락을 설명합니다.",
              "problemKo": "한국어로 1~2문장(90~170자). 기존 방식의 어떤 불편이나 한계를 어떻게 해결하는지 설명합니다.",
              "useCases": ["구체적인 활용 사례 1 (짧은 한 문장)", "구체적인 활용 사례 2 (짧은 한 문장)"],
              "tags": ["핵심키워드1", "핵심키워드2", "핵심키워드3"]
            }
            규칙:
            - 모든 문장(summaryKo, backgroundKo, problemKo, useCases)은 반드시 자연스러운 한국어 경어체(합쇼체, "~합니다 / ~입니다")로 통일합니다. 해라체("~다 / ~한다")를 사용하지 않습니다.
            - summaryKo는 저장소 이름("OO은/는 ~", "이 프로젝트는 ~")으로 시작하지 말고, 바로 핵심 기능이나 역할부터 설명합니다. (예: "조합 최적화 문제를 해결하는 Google의 오픈소스 소프트웨어 모음입니다.")
            - 영어 번역투나 과장된 수식어·감탄사 없이 담백하게 작성합니다.
            - 주어진 정보에 없는 기능이나 수치를 지어내지 않습니다.
            - backgroundKo와 problemKo가 서로 중복되지 않도록 배경(맥락)과 해결하는 문제(기능·방식)를 분리해 작성합니다.
            - useCases는 "~하려는 개발자에게 적합합니다" 같은 대상 추천 표현 대신, 실제로 어떤 작업·상황에 적용하는지 구체적인 활용 사례 2~3개로 작성합니다.
            - tags는 2~3개의 짧은 한국어 또는 영문 기술 키워드로 작성합니다.
        """.trimIndent()
    }
}
