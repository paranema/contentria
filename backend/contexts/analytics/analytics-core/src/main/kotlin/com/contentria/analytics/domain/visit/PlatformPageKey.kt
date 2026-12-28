package com.contentria.analytics.domain.visit

/**
 * 블로그 외 플랫폼 주요 메뉴(홈·큐레이션·채용)의 방문 집계 식별자입니다.
 */
enum class PlatformPageKey(
    val key: String,
    val label: String,
) {
    HOME("home", "홈"),
    TRENDS("trends", "GitHub 트렌드"),
    NEWS("news", "개발 뉴스"),
    BRIEFING("briefing", "정책 브리핑"),
    BILLS("bills", "국회 법안"),
    JOBS("jobs", "테크 기업 채용");

    companion object {
        fun fromKey(raw: String?): PlatformPageKey? {
            if (raw.isNullOrBlank()) return null
            val normalized = raw.trim().lowercase()
            return entries.firstOrNull { it.key == normalized }
        }
    }
}
