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
}
