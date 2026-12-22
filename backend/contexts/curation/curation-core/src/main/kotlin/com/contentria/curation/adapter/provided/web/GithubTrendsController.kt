package com.contentria.curation.adapter.provided.web

import com.contentria.curation.application.provided.CollectGithubTrendsResult
import com.contentria.curation.application.provided.CollectGithubTrendsUseCase
import com.contentria.curation.application.provided.GithubTrendsPage
import com.contentria.curation.application.provided.GithubTrendsQuery
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

/** GitHub Trending 큐레이션 공개 조회 및 관리자 수동 수집 엔드포인트입니다. */
@RestController
class GithubTrendsController(
    private val query: GithubTrendsQuery,
    private val collectUseCase: CollectGithubTrendsUseCase,
) {

    @GetMapping("/curation/github-trends")
    fun getGithubTrends(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
        @RequestParam(required = false) language: String?,
        @RequestParam(defaultValue = "25") limit: Int,
    ): GithubTrendsPage = query.getDailyTrends(date = date, language = language, limit = limit)

    @PostMapping("/admin/curation/github-trends/collect")
    fun collectGithubTrends(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
    ): CollectGithubTrendsResult = collectUseCase.collectDaily(targetDate = date)
}
