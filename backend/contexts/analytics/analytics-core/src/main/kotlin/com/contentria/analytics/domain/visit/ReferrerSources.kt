package com.contentria.analytics.domain.visit

/**
 * 방문 기록의 `referrer_host`를 사용자 친화적인 유입 채널 그룹으로 정규화합니다.
 * 예: `www.google.com`, `google.co.kr` -> `Google` (`search`).
 */
object ReferrerSources {

    data class Source(
        val key: String,
        val label: String,
        val category: String,
    )

    private val DIRECT = Source("direct", "직접 유입 / 북마크", "direct")
    private val INTERNAL = Source("internal", "Contentria 내부 이동", "internal")
    private val GOOGLE = Source("google", "Google", "search")
    private val NAVER = Source("naver", "Naver", "search")
    private val DAUM_KAKAO = Source("daum-kakao", "Daum / Kakao", "search")
    private val BING = Source("bing", "Bing", "search")
    private val DUCKDUCKGO = Source("duckduckgo", "DuckDuckGo", "search")
    private val AI_SEARCH = Source("ai-search", "AI 검색", "search")
    private val GITHUB = Source("github", "GitHub", "community")
    private val X = Source("x", "X (Twitter)", "social")
    private val LINKEDIN = Source("linkedin", "LinkedIn", "social")
    private val THREADS = Source("threads", "Threads", "social")
    private val FACEBOOK = Source("facebook", "Facebook", "social")
    private val YOUTUBE = Source("youtube", "YouTube", "social")
    private val REDDIT = Source("reddit", "Reddit", "community")
    private val HACKER_NEWS = Source("hackernews", "Hacker News", "community")
    private val VELOG = Source("velog", "Velog", "community")
    private val TISTORY = Source("tistory", "Tistory", "community")

    fun classify(rawHost: String?): Source {
        val host = rawHost?.trim()?.lowercase()?.removeSuffix(".")?.takeIf { it.isNotEmpty() } ?: return DIRECT

        return when {
            host == "contentria.com" || host.endsWith(".contentria.com") || host == "localhost" -> INTERNAL
            host == "google.com" || host.startsWith("google.") || host.contains(".google.") -> GOOGLE
            host == "naver.com" || host.endsWith(".naver.com") -> NAVER
            host == "daum.net" || host.endsWith(".daum.net") || host == "kakao.com" || host.endsWith(".kakao.com") -> DAUM_KAKAO
            host == "bing.com" || host.endsWith(".bing.com") -> BING
            host == "duckduckgo.com" || host.endsWith(".duckduckgo.com") -> DUCKDUCKGO
            host in setOf("chatgpt.com", "chat.openai.com", "perplexity.ai", "www.perplexity.ai", "claude.ai") -> AI_SEARCH
            host == "github.com" || host.endsWith(".github.com") -> GITHUB
            host in setOf("x.com", "www.x.com", "twitter.com", "www.twitter.com", "t.co") -> X
            host == "linkedin.com" || host.endsWith(".linkedin.com") || host == "lnkd.in" -> LINKEDIN
            host == "threads.net" || host.endsWith(".threads.net") -> THREADS
            host == "facebook.com" || host.endsWith(".facebook.com") -> FACEBOOK
            host == "youtube.com" || host.endsWith(".youtube.com") || host == "youtu.be" -> YOUTUBE
            host == "reddit.com" || host.endsWith(".reddit.com") -> REDDIT
            host == "news.ycombinator.com" -> HACKER_NEWS
            host == "velog.io" || host.endsWith(".velog.io") -> VELOG
            host == "tistory.com" || host.endsWith(".tistory.com") -> TISTORY
            else -> {
                val clean = host.removePrefix("www.").removePrefix("m.")
                Source(clean, clean, "external")
            }
        }
    }
}
