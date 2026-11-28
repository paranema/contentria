package com.contentria.publishing.application.service

import com.contentria.publishing.application.required.MarkdownPlainText
import com.contentria.publishing.domain.post.PostSummary
import org.springframework.stereotype.Component

/** 작성자가 요약문을 직접 입력하지 않으면 본문 앞 150자를 추출하여 요약문으로 사용합니다 (01-rules, 처음 정하는 값). */
@Component
class PostSummaries(private val plainText: MarkdownPlainText) {

    fun of(body: String, written: String?): PostSummary =
        written?.takeIf { it.isNotBlank() }?.let(PostSummary::written)
            ?: PostSummary.derived(plainText.of(body).take(PostSummary.DERIVED_LENGTH))
}
