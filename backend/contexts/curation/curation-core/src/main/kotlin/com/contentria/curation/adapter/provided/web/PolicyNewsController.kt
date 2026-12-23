package com.contentria.curation.adapter.provided.web

import com.contentria.curation.application.provided.CollectPolicyNewsResult
import com.contentria.curation.application.provided.CollectPolicyNewsUseCase
import com.contentria.curation.application.provided.PolicyNewsPage
import com.contentria.curation.application.provided.PolicyNewsQuery
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

/** 대한민국 정책브리핑 일간 정책뉴스 공개 조회 및 관리자 수동 수집 엔드포인트입니다. */
@RestController
class PolicyNewsController(
    private val query: PolicyNewsQuery,
    private val collectUseCase: CollectPolicyNewsUseCase,
) {

    @GetMapping("/curation/policy-news")
    fun getPolicyNews(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
        @RequestParam(required = false) category: String?,
        @RequestParam(defaultValue = "20") limit: Int,
    ): PolicyNewsPage = query.getDailyPolicyNews(date = date, category = category, limit = limit)

    @PostMapping("/admin/curation/policy-news/collect")
    fun collectPolicyNews(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
    ): CollectPolicyNewsResult = collectUseCase.collectDaily(targetDate = date)
}
