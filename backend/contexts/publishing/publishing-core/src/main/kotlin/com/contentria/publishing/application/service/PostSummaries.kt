package com.contentria.publishing.application.service

import com.contentria.publishing.application.required.MarkdownPlainText
import com.contentria.publishing.domain.post.PostSummary
import org.springframework.stereotype.Component

/** 작성자가 요약문을 직접 입력하지 않으면 본문 앞 150자에서 어절 단위로 요약문을 추출합니다 (01-rules, 처음 정하는 값). */
@Component
class PostSummaries(private val plainText: MarkdownPlainText) {

    fun of(body: String, written: String?): PostSummary =
        written?.takeIf { it.isNotBlank() }?.let(PostSummary::written)
            ?: PostSummary.derived(truncateCleanly(plainText.of(body), PostSummary.DERIVED_LENGTH))

    private fun truncateCleanly(text: String, maxLength: Int): String {
        if (text.length <= maxLength) return text

        val headLimit = maxLength - 1
        val head = text.substring(0, headLimit)
        val cutAtWordBoundary = if (text[headLimit].isWhitespace()) {
            head
        } else {
            val lastSpace = head.lastIndexOf(' ')
            if (lastSpace >= headLimit - WORD_BOUNDARY_LOOKBACK && lastSpace > 0) {
                head.substring(0, lastSpace)
            } else {
                head
            }
        }

        val cleaned = cutAtWordBoundary.trimEnd { it.isWhitespace() || it in TRAILING_PUNCTUATION }
        return if (cleaned.isEmpty()) "${head.trimEnd()}…" else "$cleaned…"
    }

    private companion object {
        const val WORD_BOUNDARY_LOOKBACK = 20
        const val TRAILING_PUNCTUATION = ",;:·"
    }
}
