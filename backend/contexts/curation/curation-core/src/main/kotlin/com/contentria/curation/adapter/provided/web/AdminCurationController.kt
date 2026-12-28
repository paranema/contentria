package com.contentria.curation.adapter.provided.web

import com.contentria.curation.application.provided.CurationAdminUseCase
import com.contentria.curation.application.provided.CurationJobProgress
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RestController

/** 관리자 콘솔용 큐레이션 비동기 수동 수집 및 진행률 조회 엔드포인트입니다. */
@RestController
class AdminCurationController(
    private val curationAdminUseCase: CurationAdminUseCase,
) {

    @GetMapping("/admin/curation/status")
    fun getStatuses(): List<CurationJobProgress> = curationAdminUseCase.getStatuses()

    @PostMapping("/admin/curation/{type}/trigger")
    fun trigger(@PathVariable type: String): ResponseEntity<CurationJobProgress> =
        ResponseEntity.accepted().body(curationAdminUseCase.trigger(type))
}
