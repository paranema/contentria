package com.contentria.curation.adapter.provided.web

import com.contentria.curation.application.provided.CollectHackerNewsResult
import com.contentria.curation.application.provided.CollectHackerNewsUseCase
import com.contentria.curation.application.provided.HackerNewsPage
import com.contentria.curation.application.provided.HackerNewsQuery
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

/** Hacker News 일간 개발 뉴스 공개 조회 및 관리자 수동 수집 엔드포인트입니다. */
@RestController
class HackerNewsController(
    private val query: HackerNewsQuery,
    private val collectUseCase: CollectHackerNewsUseCase,
) {

    @GetMapping("/curation/hacker-news")
    fun getHackerNews(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
        @RequestParam(required = false) category: String?,
        @RequestParam(defaultValue = "20") limit: Int,
    ): HackerNewsPage = query.getDailyNews(date = date, category = category, limit = limit)

    @PostMapping("/admin/curation/hacker-news/collect")
    fun collectHackerNews(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
    ): CollectHackerNewsResult = collectUseCase.collectDaily(targetDate = date)
}
