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
 * 특정 날짜(KST 기준)의 대한민국 정책브리핑 일간 정책뉴스 스냅샷 항목입니다.
 * 30일 이상 지난 스냅샷은 수집 배치에서 자동 정리합니다.
 */
@Entity
@Table(name = "policy_news_entry", schema = CurationSchema.NAME)
@NamedQuery(
    name = "PolicyNewsEntry.findDistinctTrendDatesDesc",
    query = "select distinct e.trendDate from PolicyNewsEntry e order by e.trendDate desc",
)
class PolicyNewsEntry(
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = UUID.randomUUID(),

    @Column(name = "trend_date", nullable = false)
    val trendDate: LocalDate,

    @Column(name = "rank", nullable = false)
    val rank: Short,

    @Column(name = "news_id", nullable = false, length = 64)
    val newsId: String,

    @Column(name = "title", nullable = false, columnDefinition = "TEXT")
    val title: String,

    @Column(name = "ministry", nullable = false, length = 128)
    val ministry: String,

    @Column(name = "article_url", nullable = false, length = 1024)
    val articleUrl: String,

    @Column(name = "category", nullable = false, length = 32)
    val category: String,

    @Column(name = "summary_ko", columnDefinition = "TEXT")
    val summaryKo: String?,

    @Column(name = "tags", nullable = false, columnDefinition = "TEXT")
    val tags: String,

    @Column(name = "published_at")
    val publishedAt: Instant?,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant,
) {
    fun tagList(): List<String> =
        tags.split(',').map(String::trim).filter(String::isNotEmpty)

    companion object {
        val ALLOWED_CATEGORIES: List<String> = listOf(
            "경제",
            "금융",
            "복지",
            "주거",
            "교육",
            "IT",
            "외교",
            "행정",
        )

        private val LEGACY_CATEGORY_MAP: Map<String, String> = mapOf(
            "경제·금융" to "경제",
            "복지·고용" to "복지",
            "주거·교통" to "주거",
            "교육·문화" to "교육",
            "과학·IT" to "IT",
            "외교·안보" to "외교",
            "행정·기타" to "행정",
        )

        fun normalizeCategory(raw: String?): String {
            val trimmed = raw?.trim() ?: return "행정"
            LEGACY_CATEGORY_MAP[trimmed]?.let { return it }
            return ALLOWED_CATEGORIES.firstOrNull { it.equals(trimmed, ignoreCase = true) } ?: "행정"
        }

        fun serializeTags(tags: List<String>): String =
            tags.map(String::trim).filter(String::isNotEmpty).distinct().take(3).joinToString(",")
    }
}
