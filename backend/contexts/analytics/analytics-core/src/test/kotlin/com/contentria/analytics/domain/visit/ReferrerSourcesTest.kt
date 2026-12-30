package com.contentria.analytics.domain.visit

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ReferrerSourcesTest {

    @Test
    fun `유입 호스트가 없거나 공백이면 직접 유입으로 분류한다`() {
        assertThat(ReferrerSources.classify(null)).isEqualTo(ReferrerSources.Source("direct", "직접 유입 / 북마크", "direct"))
        assertThat(ReferrerSources.classify("   ")).isEqualTo(ReferrerSources.Source("direct", "직접 유입 / 북마크", "direct"))
    }

    @Test
    fun `검색엔진·SNS·커뮤니티·내부 이동 도메인을 일관된 그룹으로 정규화한다`() {
        assertThat(ReferrerSources.classify("www.google.com").key).isEqualTo("google")
        assertThat(ReferrerSources.classify("google.co.kr").key).isEqualTo("google")
        assertThat(ReferrerSources.classify("m.search.naver.com").key).isEqualTo("naver")
        assertThat(ReferrerSources.classify("www.contentria.com").key).isEqualTo("internal")
        assertThat(ReferrerSources.classify("t.co").key).isEqualTo("x")
        assertThat(ReferrerSources.classify("chatgpt.com").key).isEqualTo("ai-search")
        assertThat(ReferrerSources.classify("github.com").key).isEqualTo("github")
    }

    @Test
    fun `알려지지 않은 외부 도메인은 www 및 m 접두사를 제거해 표시한다`() {
        val result = ReferrerSources.classify("www.geeknews.example.com")
        assertThat(result).isEqualTo(ReferrerSources.Source("geeknews.example.com", "geeknews.example.com", "external"))
    }
}
