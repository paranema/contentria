package com.contentria.curation.adapter.provided.web

import com.contentria.curation.application.provided.CollectTechJobsResult
import com.contentria.curation.application.provided.CollectTechJobsUseCase
import com.contentria.curation.application.provided.TechJobQuery
import com.contentria.curation.application.provided.TechJobsPage
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/** 테크 기업 엔지니어링 채용 공고 공개 조회 및 관리자 수동 수집 엔드포인트입니다. */
@RestController
class TechJobController(
    private val query: TechJobQuery,
    private val collectUseCase: CollectTechJobsUseCase,
) {

    @GetMapping("/curation/jobs")
    fun getTechJobs(
        @RequestParam(required = false) region: String?,
        @RequestParam(required = false) family: String?,
        @RequestParam(required = false) company: String?,
        @RequestParam(required = false) tech: String?,
        @RequestParam(required = false, name = "q") q: String?,
        @RequestParam(defaultValue = "80") limit: Int,
    ): TechJobsPage = query.getOpenJobs(
        region = region,
        family = family,
        company = company,
        tech = tech,
        query = q,
        limit = limit,
    )

    @PostMapping("/admin/curation/jobs/collect")
    fun collectTechJobs(): CollectTechJobsResult = collectUseCase.collectDaily()
}
