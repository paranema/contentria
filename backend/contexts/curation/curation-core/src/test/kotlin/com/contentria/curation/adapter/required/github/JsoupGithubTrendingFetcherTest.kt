package com.contentria.curation.adapter.required.github

import com.contentria.curation.config.CurationProperties
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class JsoupGithubTrendingFetcherTest {

    private val fetcher = JsoupGithubTrendingFetcher(CurationProperties())

    @Test
    fun `GitHub Trending HTML에서 저장소 순위와 지표를 정확히 파싱한다`() {
        val html = """
            <html><body>
              <article class="Box-row">
                <h2><a href="/owner-one/awesome-ai"> owner-one / awesome-ai </a></h2>
                <p>Open source AI agent framework</p>
                <div>
                  <span itemprop="programmingLanguage">TypeScript</span>
                  <a href="/owner-one/awesome-ai/stargazers"> 12,345 </a>
                  <a href="/owner-one/awesome-ai/forks"> 678 </a>
                  <span>1,234 stars today</span>
                </div>
              </article>
              <article class="Box-row">
                <h2><a href="/kotlin-org/fast-lib">kotlin-org / fast-lib</a></h2>
                <p>Lightweight Kotlin utility</p>
                <div>
                  <span itemprop="programmingLanguage">Kotlin</span>
                  <a href="/kotlin-org/fast-lib/stargazers">980</a>
                  <a href="/kotlin-org/fast-lib/forks">42</a>
                  <span>150 stars today</span>
                </div>
              </article>
            </body></html>
        """.trimIndent()

        val repos = fetcher.parseHtml(html)

        assertThat(repos).hasSize(2)
        assertThat(repos[0].rank).isEqualTo(1)
        assertThat(repos[0].repoFullName).isEqualTo("owner-one/awesome-ai")
        assertThat(repos[0].repoUrl).isEqualTo("https://github.com/owner-one/awesome-ai")
        assertThat(repos[0].description).isEqualTo("Open source AI agent framework")
        assertThat(repos[0].language).isEqualTo("TypeScript")
        assertThat(repos[0].totalStars).isEqualTo(12345)
        assertThat(repos[0].forks).isEqualTo(678)
        assertThat(repos[0].starsToday).isEqualTo(1234)

        assertThat(repos[1].rank).isEqualTo(2)
        assertThat(repos[1].repoFullName).isEqualTo("kotlin-org/fast-lib")
        assertThat(repos[1].language).isEqualTo("Kotlin")
        assertThat(repos[1].starsToday).isEqualTo(150)
    }
}
