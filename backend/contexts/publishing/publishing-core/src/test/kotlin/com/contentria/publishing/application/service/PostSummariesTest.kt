package com.contentria.publishing.application.service

import com.contentria.publishing.adapter.required.markdown.CommonmarkPlainText
import com.contentria.publishing.domain.post.PostSummary
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class PostSummariesTest {

    private val summaries = PostSummaries(CommonmarkPlainText())

    @Test
    @DisplayName("150자 이하 본문은 말줄임표 없이 원문 그대로 추출한다")
    fun `keeps short body without ellipsis`() {
        val summary = summaries.of("짧은 본문 문장입니다.", written = null)

        assertThat(summary.text).isEqualTo("짧은 본문 문장입니다.")
        assertThat(summary.writtenByAuthor).isFalse()
    }

    @Test
    @DisplayName("150자를 넘는 본문은 음절 중간에서 끊지 않고 어절 경계에서 말줄임표로 마무리한다")
    fun `truncates long body at word boundary with ellipsis`() {
        val body =
            "도메인별로 API가 깔끔하게 분리된 백엔드와 함께 프론트엔드를 구성하다 보면 화면 하나를 그리기 위해 여러 API의 응답을 합쳐야 하는 순간을 자주 만납니다. " +
                "예를 들어 홈 화면의 게시글 카드 하나만 보더라도 다음 네 가지 정보가 함께 필요합니다. 출판 API가 내려주는 본문 요약과 미디어 미리보기 정보를 함께 조합합니다."

        val summary = summaries.of(body, written = null)

        assertThat(summary.text.length).isLessThanOrEqualTo(PostSummary.DERIVED_LENGTH)
        assertThat(summary.text).endsWith("출판 API가…")
        assertThat(summary.text).doesNotContain("내려주")
    }

    @Test
    @DisplayName("띄어쓰기가 전혀 없는 긴 문자열도 150자 이내에서 말줄임표로 안전하게 자른다")
    fun `truncates spaceless text within derived length`() {
        val summary = summaries.of("가".repeat(200), written = null)

        assertThat(summary.text).hasSize(PostSummary.DERIVED_LENGTH)
        assertThat(summary.text).endsWith("…")
    }
}
