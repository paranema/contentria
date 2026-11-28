package com.contentria.publishing.domain.post

/**
 * 게시글 목록에 노출되는 요약문입니다. 작성자가 직접 작성했는지 본문에서 추출했는지를 함께 기억하여,
 * 추출된 요약문이 본문 수정에 따라 함께 갱신될 수 있도록 합니다.
 *
 * 도메인 계층은 마크다운 파서에 의존하지 않으므로 본문 추출 자체는 유스케이스에서 수행합니다 (docs/contexts/publishing/02-implementation.md, 규칙과 도메인 메서드).
 */
class PostSummary private constructor(val text: String, val writtenByAuthor: Boolean) {

    companion object {
        const val MAX_LENGTH = 300

        /** 본문에서 요약문을 자동 추출할 때 자르는 최대 글자 수입니다. */
        const val DERIVED_LENGTH = 150

        fun written(text: String): PostSummary = PostSummary(validated(text.trim()), writtenByAuthor = true)

        fun derived(text: String): PostSummary = PostSummary(validated(text.trim()), writtenByAuthor = false)

        private fun validated(text: String): String {
            if (text.length > MAX_LENGTH) throw PostException.InvalidSummary(text.length)
            return text
        }
    }
}
