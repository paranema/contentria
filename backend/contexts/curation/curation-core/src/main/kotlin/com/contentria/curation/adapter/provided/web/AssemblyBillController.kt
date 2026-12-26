package com.contentria.curation.adapter.provided.web

import com.contentria.curation.application.provided.AssemblyBillPage
import com.contentria.curation.application.provided.AssemblyBillQuery
import com.contentria.curation.application.provided.CollectAssemblyBillsResult
import com.contentria.curation.application.provided.CollectAssemblyBillsUseCase
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

/** 국회 발의 법률안 공개 조회 및 관리자 수동 수집 엔드포인트입니다. */
@RestController
class AssemblyBillController(
    private val query: AssemblyBillQuery,
    private val collectUseCase: CollectAssemblyBillsUseCase,
) {

    @GetMapping("/curation/assembly-bills")
    fun getAssemblyBills(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
        @RequestParam(required = false) category: String?,
        @RequestParam(defaultValue = "20") limit: Int,
    ): AssemblyBillPage = query.getDailyBills(date = date, category = category, limit = limit)

    @PostMapping("/admin/curation/assembly-bills/collect")
    fun collectAssemblyBills(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
    ): CollectAssemblyBillsResult = collectUseCase.collectDaily(targetDate = date)
}
