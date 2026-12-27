package com.contentria.curation.adapter.required.jobs

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import tools.jackson.databind.ObjectMapper

class PublicAtsJobFetcherTest {

    private val fetcher = PublicAtsJobFetcher(ObjectMapper())

    @Test
    fun `당근과 센드버드의 구 Greenhouse 링크를 공고 상세 페이지 URL로 정규화한다`() {
        val daangnUrl = fetcher.resolveGreenhouseApplyUrl(
            companySlug = "daangn",
            boardSlug = "daangn",
            externalId = "6043519003",
            rawUrl = "https://about.daangn.com?gh_jid=6043519003",
        )
        assertThat(daangnUrl).isEqualTo("https://careers.daangn.com/jobs/role/6043519003/")

        val sendbirdUrl = fetcher.resolveGreenhouseApplyUrl(
            companySlug = "sendbird",
            boardSlug = "sendbird",
            externalId = "8276047002",
            rawUrl = "https://sendbird.com/careers?gh_jid=8276047002",
        )
        assertThat(sendbirdUrl)
            .isEqualTo("https://boards.greenhouse.io/embed/job_app?for=sendbird&token=8276047002")

        val anthropicUrl = fetcher.resolveGreenhouseApplyUrl(
            companySlug = "anthropic",
            boardSlug = "anthropic",
            externalId = "5480986008",
            rawUrl = "https://job-boards.greenhouse.io/anthropic/jobs/5480986008",
        )
        assertThat(anthropicUrl).isEqualTo("https://job-boards.greenhouse.io/anthropic/jobs/5480986008")
    }

    @Test
    fun `그리팅 __NEXT_DATA__에서 공고 목록과 원문 링크를 추출한다`() {
        val html = """
            <html><body>
              <script id="__NEXT_DATA__" type="application/json">
                {
                  "props": {
                    "pageProps": {
                      "dehydratedState": {
                        "queries": [
                          {
                            "queryKey": ["openings"],
                            "state": {
                              "data": [
                                {
                                  "openingId": 245715,
                                  "title": "Backend Engineer (Kotlin)",
                                  "openingJobPosition": {
                                    "openingJobPositions": [
                                      {
                                        "workspaceJob": { "job": "Backend" },
                                        "workspacePlace": { "location": "무신사 성수 오피스" }
                                      }
                                    ]
                                  }
                                }
                              ]
                            }
                          }
                        ]
                      }
                    }
                  }
                }
              </script>
            </body></html>
        """.trimIndent()

        val jobs = fetcher.parseGreetingHtml(html, "https://www.musinsacareers.com/ko/home", "성수")
        assertThat(jobs).hasSize(1)
        assertThat(jobs[0].externalId).isEqualTo("245715")
        assertThat(jobs[0].title).isEqualTo("Backend Engineer (Kotlin)")
        assertThat(jobs[0].department).isEqualTo("Backend")
        assertThat(jobs[0].locationRaw).isEqualTo("무신사 성수 오피스 (성수, 한국)")
        assertThat(jobs[0].applyUrl).isEqualTo("https://www.musinsacareers.com/ko/o/245715")
    }

    @Test
    fun `그리팅 근무지에 회사명만 있어도 국내 오피스로 정규화하고 해외 근무 공고는 유지해 필터링되게 한다`() {
        val html = """
            <html><body>
              <script id="__NEXT_DATA__" type="application/json">
                {
                  "props": {
                    "pageProps": {
                      "dehydratedState": {
                        "queries": [
                          {
                            "queryKey": ["openings"],
                            "state": {
                              "data": [
                                {
                                  "openingId": 1001,
                                  "title": "자율주행 AI 엔지니어",
                                  "openingJobPosition": {
                                    "openingJobPositions": [
                                      { "workspacePlace": { "location": "카카오모빌리티" } }
                                    ]
                                  }
                                },
                                {
                                  "openingId": 1002,
                                  "title": "AI SW Engineer",
                                  "openingJobPosition": {
                                    "openingJobPositions": [
                                      { "workspacePlace": { "location": "Nota AI GmbH (독일 베를린 근무)" } }
                                    ]
                                  }
                                }
                              ]
                            }
                          }
                        ]
                      }
                    }
                  }
                }
              </script>
            </body></html>
        """.trimIndent()

        val jobs = fetcher.parseGreetingHtml(html, "https://kakaomobility.career.greetinghr.com/ko/home", "판교")
        assertThat(jobs).hasSize(2)
        assertThat(com.contentria.curation.domain.JobClassifier.isKoreaLocation(jobs[0].locationRaw)).isTrue()
        assertThat(com.contentria.curation.domain.JobClassifier.isKoreaLocation(jobs[1].locationRaw)).isFalse()
    }

    @Test
    fun `자사 페이지 HTML의 그리팅 공고 링크 목록을 중복 없이 추출한다`() {
        val html = """
            <html><body>
              <a href="https://bucketplace.career.greetinghr.com/ko/o/216240">Senior Backend Engineer, Commerce</a>
              <a href="https://bucketplace.career.greetinghr.com/ko/o/216240">Senior Backend Engineer, Commerce</a>
              <a href="https://bucketplace.career.greetinghr.com/ko/o/198761">Senior Machine Learning Engineer, Search</a>
            </body></html>
        """.trimIndent()

        val jobs = fetcher.parseGreetingLinksHtml(html, "서초")
        assertThat(jobs).hasSize(2)
        assertThat(jobs[0].externalId).isEqualTo("216240")
        assertThat(jobs[0].applyUrl).isEqualTo("https://bucketplace.career.greetinghr.com/ko/o/216240")
        assertThat(jobs[1].title).isEqualTo("Senior Machine Learning Engineer, Search")
    }
}
