package com.contentria.publishing.application.required

/** 요약문 추출을 위해 마크다운 본문에서 문법 요소를 제거한 일반 텍스트를 반환합니다. */
interface MarkdownPlainText {
    fun of(markdown: String): String
}
