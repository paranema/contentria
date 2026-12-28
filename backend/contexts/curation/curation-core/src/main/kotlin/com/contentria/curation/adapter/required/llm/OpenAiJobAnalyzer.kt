package com.contentria.curation.adapter.required.llm

import com.contentria.curation.application.required.TechJobAnalysisResult
import com.contentria.curation.application.required.TechJobAnalysisTarget
import com.contentria.curation.application.required.TechJobAnalyzer
import com.contentria.curation.config.CurationProperties
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import tools.jackson.databind.ObjectMapper

/**
 * OpenAI 호환 Chat Completions API를 호출해 채용 공고 JD 본문에서
 * '해결하는 문제 · 주요 역할 · 기대하는 경험 · 추천 블로그 글 주제'를 추출하는 어댑터입니다.
 */
@Component
class OpenAiJobAnalyzer(
    private val properties: CurationProperties,
    private val objectMapper: ObjectMapper,
) : TechJobAnalyzer {

    private val log = LoggerFactory.getLogger(javaClass)

    private val client: RestClient by lazy {
        RestClient.builder()
            .baseUrl(properties.llm.baseUrl.trimEnd('/'))
            .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer ${properties.llm.apiKey}")
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .build()
    }

    override fun analyze(target: TechJobAnalysisTarget): TechJobAnalysisResult? {
        if (properties.llm.apiKey.isBlank() || target.descriptionText.isBlank()) {
            return null
        }

        val userPrompt = buildString {
            appendLine("기업: ${target.companyName}")
            appendLine("포지션: ${target.title}")
            appendLine("직군: ${target.jobFamily}")
            appendLine("JD 본문:")
            appendLine(target.descriptionText.take(MAX_JD_CHARS))
        }

        val requestBody = mapOf(
            "model" to properties.llm.model,
            "response_format" to mapOf("type" to "json_object"),
            "messages" to listOf(
                mapOf("role" to "system", "content" to SYSTEM_PROMPT),
                mapOf("role" to "user", "content" to userPrompt),
            ),
        )

        return try {
            val responseBody = client.post()
                .uri("/chat/completions")
                .body(requestBody)
                .retrieve()
                .body(ByteArray::class.java)
                ?.toString(Charsets.UTF_8)
                ?: return null
            parseCompletionJson(responseBody)
        } catch (ex: Exception) {
            log.warn("Failed to analyze JD for {} - {}: {}", target.companyName, target.title, ex.message)
            null
        }
    }

    internal fun parseCompletionJson(responseBody: String): TechJobAnalysisResult? {
        return try {
            val root = objectMapper.readTree(responseBody)
            val content = root.path("choices").path(0).path("message").path("content").asText("")
            if (content.isBlank()) return null

            val payload = objectMapper.readTree(content)
            val problemKo = payload.path("problemKo").asText("").trim()
            if (problemKo.isBlank()) return null

            val roleKo = payload.path("roleKo").asText("").trim().takeIf(String::isNotEmpty)
            val expNode = payload.path("expectations")
            val expectations = if (expNode.isArray) {
                expNode.mapNotNull { it.asText("").trim().takeIf(String::isNotEmpty) }.take(3)
            } else {
                emptyList()
            }
            val blogTopicKo = payload.path("blogTopicKo").asText("").trim().takeIf(String::isNotEmpty)
            val rawCareerLevel = payload.path("careerLevel").asText("").trim()
            val careerLevel = rawCareerLevel.takeIf { it in ALLOWED_CAREER_LEVELS }
            val careerLabel = payload.path("careerLabel").asText("").trim().takeIf(String::isNotEmpty)

            TechJobAnalysisResult(
                problemKo = problemKo,
                roleKo = roleKo,
                expectations = expectations,
                blogTopicKo = blogTopicKo,
                careerLevel = careerLevel,
                careerLabel = careerLabel,
            )
        } catch (ex: Exception) {
            log.warn("Failed to parse LLM job analysis response: {}", ex.message)
            null
        }
    }

    companion object {
        private const val MAX_JD_CHARS = 3_500
        private val ALLOWED_CAREER_LEVELS = setOf("신입", "경력", "경력무관", "인턴")

        private val SYSTEM_PROMPT = """
            당신은 시니어 소프트웨어 엔지니어이자 커리어 큐레이터입니다.
            주어진 채용 공고(JD)를 읽고, 단순한 기술 스택 나열이 아니라 "이 팀이 어떤 문제를 해결하는지"와 "어떤 문제 해결 경험을 가진 사람을 찾는지" 중심으로 다음 JSON 객체만 응답하세요.
            {
              "problemKo": "한국어 1~2문장(80~160자). 이 팀과 포지션이 해결하려는 핵심 기술적·비즈니스 문제를 구체적으로 설명합니다.",
              "roleKo": "한국어 1~2문장(80~160자). 합류 후 직접 맡게 되는 주요 업무와 책임을 설명합니다.",
              "expectations": [
                "단순 언어·프레임워크 나열 대신, JD가 요구하는 핵심 문제 해결 경험·역량 1 (짧은 한 문장)",
                "핵심 문제 해결 경험·역량 2 (짧은 한 문장)"
              ],
              "blogTopicKo": "이 포지션에 지원할 때 이력서·포트폴리오로 어필할 수 있는 기술 블로그 글 주제 1줄 제안",
              "careerLevel": "JD 본문에 경력 조건이 명시된 경우 '신입', '경력', '경력무관', '인턴' 중 하나, 없으면 빈 문자열",
              "careerLabel": "명시된 경우 '신입', '인턴', '경력무관', '경력', '경력 3년↑', '경력 5~8년' 형태로 간결히 표기, 없으면 빈 문자열"
            }
            규칙:
            - 모든 문장(problemKo, roleKo, expectations, blogTopicKo)은 반드시 자연스러운 한국어 경어체(합쇼체, "~합니다 / ~입니다")로 통일합니다.
            - JD 본문에 없는 연봉·복지·조건을 지어내지 않습니다.
            - 영어 JD라도 자연스러운 한국어로 풀어 쓰며 번역투와 과장된 수식어를 피합니다.
        """.trimIndent()
    }
}
