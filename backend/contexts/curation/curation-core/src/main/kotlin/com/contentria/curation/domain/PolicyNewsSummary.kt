package com.contentria.curation.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

/**
 * 동일 정책뉴스 항목의 LLM 핵심 요약 결과를 7일간 재사용하기 위한 캐시입니다.
 */
@Entity
@Table(name = "policy_news_summary", schema = CurationSchema.NAME)
class PolicyNewsSummary(
    @Id
    @Column(name = "news_id", nullable = false, length = 64, updatable = false)
    val newsId: String,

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

    fun refresh(summaryKo: String, category: String, tags: List<String>, now: Instant) {
        this.summaryKo = summaryKo
        this.category = PolicyNewsEntry.normalizeCategory(category)
        this.tags = PolicyNewsEntry.serializeTags(tags)
        this.summarizedAt = now
    }
}
