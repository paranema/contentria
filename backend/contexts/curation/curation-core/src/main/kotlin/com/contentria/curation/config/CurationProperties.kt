package com.contentria.curation.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("contentria.curation")
data class CurationProperties(
    val github: Github = Github(),
    val policyNews: PolicyNews = PolicyNews(),
    val assembly: Assembly = Assembly(),
    val llm: Llm = Llm(),
) {
    data class Github(
        val trendingUrl: String = "https://github.com/trending?since=daily",
        val apiBaseUrl: String = "https://api.github.com",
        val token: String = "",
    )

    /** 공공데이터포털 대한민국 정책브리핑 정책뉴스 API 설정입니다. */
    data class PolicyNews(
        val baseUrl: String = "https://apis.data.go.kr/1371000/policyNewsService2",
        val apiKey: String = "",
    )

    /** 대한민국 국회 열린국회정보 Open API 설정입니다. */
    data class Assembly(
        val baseUrl: String = "https://open.assembly.go.kr/portal/openapi",
        val apiKey: String = "",
        val age: Int = 22,
    )

    /**
     * OpenAI 호환 Chat Completions API 설정입니다.
     * `baseUrl`, `apiKey`, `model`만 바꾸면 OpenAI 호환 엔드포인트(Gemini 등)로도 전환할 수 있습니다.
     */
    data class Llm(
        val baseUrl: String = "https://api.openai.com/v1",
        val apiKey: String = "",
        val model: String = "gpt-6-luna",
    )
}
