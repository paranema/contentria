package com.contentria.curation.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

/**
 * 동일 발의 법률안의 LLM 쉬운 요약 결과를 7일간 재사용하기 위한 캐시입니다.
 */
@Entity
@Table(name = "assembly_bill_summary", schema = CurationSchema.NAME)
class AssemblyBillSummary(
    @Id
    @Column(name = "bill_id", nullable = false, length = 64, updatable = false)
    val billId: String,

    @Column(name = "easy_title", columnDefinition = "TEXT")
    var easyTitle: String? = null,

    @Column(name = "summary_ko", nullable = false, columnDefinition = "TEXT")
    var summaryKo: String,

    @Column(name = "category", nullable = false, length = 32)
    var category: String,

    @Column(name = "tags", nullable = false, columnDefinition = "TEXT")
    var tags: String,

    @Column(name = "summarized_at", nullable = false)
    var summarizedAt: Instant,
) {
    fun tagList(): List<String> =
        tags.split(',').map(String::trim).filter(String::isNotEmpty)

    fun refresh(
        easyTitle: String?,
        summaryKo: String,
        category: String,
        tags: List<String>,
        now: Instant,
    ) {
        this.easyTitle = easyTitle?.trim()?.takeIf(String::isNotEmpty)
        this.summaryKo = summaryKo
        this.category = AssemblyBillEntry.normalizeCategory(category)
        this.tags = AssemblyBillEntry.serializeTags(tags)
        this.summarizedAt = now
    }
}
