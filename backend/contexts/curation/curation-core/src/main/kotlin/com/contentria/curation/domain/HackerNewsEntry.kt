package com.contentria.curation.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.NamedQuery
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/**
 * 특정 날짜(KST 기준)의 Hacker News 일간 개발 뉴스 스냅샷 항목입니다.
 * 30일 이상 지난 스냅샷은 수집 배치에서 자동 정리합니다.
 */
@Entity
@Table(name = "hacker_news_entry", schema = CurationSchema.NAME)
@NamedQuery(
    name = "HackerNewsEntry.findDistinctTrendDatesDesc",
    query = "select distinct e.trendDate from HackerNewsEntry e order by e.trendDate desc",
)
class HackerNewsEntry(
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = UUID.randomUUID(),

    @Column(name = "trend_date", nullable = false)
    val trendDate: LocalDate,

    @Column(name = "rank", nullable = false)
    val rank: Short,

    @Column(name = "previous_rank")
    val previousRank: Short? = null,

    @Column(name = "hn_item_id", nullable = false)
    val hnItemId: Long,

    @Column(name = "title_en", nullable = false, columnDefinition = "TEXT")
    val titleEn: String,

    @Column(name = "title_ko", columnDefinition = "TEXT")
    val titleKo: String?,

    @Column(name = "article_url", nullable = false, length = 1024)
    val articleUrl: String,

    @Column(name = "source_domain", nullable = false, length = 255)
    val sourceDomain: String,

    @Column(name = "hn_url", nullable = false, length = 255)
    val hnUrl: String,

    @Column(name = "score", nullable = false)
    val score: Int,

    @Column(name = "comment_count", nullable = false)
    val commentCount: Int,

    @Column(name = "category", nullable = false, length = 32)
    val category: String,

    @Column(name = "summary_ko", columnDefinition = "TEXT")
    val summaryKo: String?,

    @Column(name = "tags", nullable = false, columnDefinition = "TEXT")
    val tags: String,

    @Column(name = "posted_at")
    val postedAt: Instant?,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant,
) {
    fun tagList(): List<String> =
        tags.split(',').map(String::trim).filter(String::isNotEmpty)

    companion object {
        val ALLOWED_CATEGORIES: List<String> = listOf(
            "AI",
            "백엔드",
            "프론트엔드",
            "인프라",
            "보안",
            "개발문화",
            "기타",
        )

        fun normalizeCategory(raw: String?): String {
            val trimmed = raw?.trim() ?: return "기타"
            return ALLOWED_CATEGORIES.firstOrNull { it.equals(trimmed, ignoreCase = true) } ?: "기타"
        }

        fun serializeTags(tags: List<String>): String =
            tags.map(String::trim).filter(String::isNotEmpty).distinct().take(3).joinToString(",")
    }
}
