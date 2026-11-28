package com.contentria.publishing.domain.slug

import java.util.Locale

/**
 * 게시글과 카테고리에 사용하는 슬러그 유틸리티입니다 (docs/contexts/publishing/01-rules.md, 글 slug).
 *
 * 영문 소문자, 숫자, 완성형 한글과 그 사이의 단일 하이픈만 허용하며 가독성을 위해 한글을 그대로 유지합니다.
 * 블로그 슬러그는 더 엄격한 별도 규칙([com.contentria.publishing.domain.blog.Blog])을 따릅니다.
 *
 * 순수 함수로 동작하며, 이미 사용 중인 슬러그 목록은 유스케이스에서 조회해 전달합니다.
 */
object Slugs {

    private val NOT_ALLOWED = Regex("[^a-z0-9가-힣\\s-]")
    private val WHITESPACE = Regex("\\s+")
    private val HYPHENS = Regex("-+")
    private val VALID = Regex("^[a-z0-9가-힣]+(-[a-z0-9가-힣]+)*$")

    /** [text]를 최대 [maxLength]자의 슬러그로 변환하며, 문장 부호만 있는 등 남는 문자가 없으면 [fallback]을 반환합니다. */
    fun from(text: String, fallback: String, maxLength: Int): String {
        val slug = text.trim().lowercase(Locale.ROOT)
            .replace(NOT_ALLOWED, "")
            .replace(WHITESPACE, "-")
            .replace(HYPHENS, "-")
            .trim('-')
            .take(maxLength)
            .trimEnd('-')
        return slug.ifEmpty { fallback }
    }

    /** 작성자가 직접 입력한 [slug]가 허용된 형식인지 검증합니다. */
    fun isValid(slug: String, maxLength: Int): Boolean = slug.length <= maxLength && VALID.matches(slug)

    /** [base]가 사용 중이지 않으면 그대로 반환하고, 중복되면 [maxLength] 이내에 맞도록 앞부분을 줄여 `base-2`, `base-3` 순서로 접미사를 붙입니다. */
    fun nextAvailable(base: String, taken: Set<String>, maxLength: Int): String {
        if (base !in taken) return base
        var n = 2
        while (true) {
            val suffix = "-$n"
            val candidate = base.take(maxLength - suffix.length).trimEnd('-') + suffix
            if (candidate !in taken) return candidate
            n++
        }
    }
}
