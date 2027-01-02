package com.contentria.curation.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("contentria.curation")
data class CurationProperties(
    val github: Github = Github(),
    val policyNews: PolicyNews = PolicyNews(),
    val assembly: Assembly = Assembly(),
    val dart: Dart = Dart(),
    val llm: Llm = Llm(),
    val techJobs: TechJobs = TechJobs(),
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

    /** 금융감독원 전자공시시스템 Open DART API 설정입니다. */
    data class Dart(
        val baseUrl: String = "https://opendart.fss.or.kr/api",
        val apiKey: String = "",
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

    /** 테크 기업 채용 공고 병렬 수집 동시성 및 회당 JD AI 분석 상한 설정입니다. */
    data class TechJobs(
        val concurrency: Int = DEFAULT_CONCURRENCY,
        val maxAnalysesPerRun: Int = DEFAULT_MAX_ANALYSES_PER_RUN,
    ) {
        fun effectiveConcurrency(): Int = concurrency.coerceIn(1, MAX_CONCURRENCY)

        fun effectiveMaxAnalysesPerRun(): Int = maxAnalysesPerRun.coerceAtLeast(0)

        companion object {
            const val DEFAULT_CONCURRENCY = 4
            const val MAX_CONCURRENCY = 16
            const val DEFAULT_MAX_ANALYSES_PER_RUN = 1_000
        }
    }
}
