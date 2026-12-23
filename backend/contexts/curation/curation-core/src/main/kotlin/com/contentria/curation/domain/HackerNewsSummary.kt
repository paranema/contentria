package com.contentria.curation.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

/**
 * 동일 Hacker News 항목이 여러 날 연속 순위권에 머무를 때 LLM 요약을 재사용하기 위한 캐시입니다.
 */
@Entity
@Table(name = "hacker_news_summary", schema = CurationSchema.NAME)
class HackerNewsSummary(
    @Id
    @Column(name = "hn_item_id", nullable = false, updatable = false)
    val hnItemId: Long,

    @Column(name = "title_ko", nullable = false, columnDefinition = "TEXT")
    var titleKo: String,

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

    fun refresh(titleKo: String, summaryKo: String, category: String, tags: List<String>, now: Instant) {
        this.titleKo = titleKo
        this.summaryKo = summaryKo
        this.category = HackerNewsEntry.normalizeCategory(category)
        this.tags = HackerNewsEntry.serializeTags(tags)
        this.summarizedAt = now
    }
}
