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
 * 특정 날짜(KST 기준)의 국회 발의 법률안 일간 스냅샷 항목입니다.
 * 30일 이상 지난 스냅샷은 수집 배치에서 자동 정리합니다.
 */
@Entity
@Table(name = "assembly_bill_entry", schema = CurationSchema.NAME)
@NamedQuery(
    name = "AssemblyBillEntry.findDistinctTrendDatesDesc",
    query = "select distinct e.trendDate from AssemblyBillEntry e order by e.trendDate desc",
)
class AssemblyBillEntry(
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = UUID.randomUUID(),

    @Column(name = "trend_date", nullable = false)
    val trendDate: LocalDate,

    @Column(name = "rank", nullable = false)
    val rank: Short,

    @Column(name = "bill_id", nullable = false, length = 64)
    val billId: String,

    @Column(name = "bill_no", nullable = false, length = 32)
    val billNo: String,

    @Column(name = "bill_name", nullable = false, columnDefinition = "TEXT")
    val billName: String,

    @Column(name = "easy_title", columnDefinition = "TEXT")
    val easyTitle: String? = null,

    @Column(name = "proposer", nullable = false, length = 255)
    val proposer: String,

    @Column(name = "committee", nullable = false, length = 128)
    val committee: String,

    @Column(name = "propose_date")
    val proposeDate: LocalDate?,

    @Column(name = "proc_result", nullable = false, length = 64)
    val procResult: String,

    @Column(name = "detail_url", nullable = false, length = 1024)
    val detailUrl: String,

    @Column(name = "category", nullable = false, length = 32)
    val category: String,

    @Column(name = "summary_ko", columnDefinition = "TEXT")
    val summaryKo: String?,

    @Column(name = "tags", nullable = false, columnDefinition = "TEXT")
    val tags: String,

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
            "복지·노동" to "복지",
            "주거·교통" to "주거",
            "교육·문화" to "교육",
            "과학·IT" to "IT",
            "사법·행정" to "행정",
            "외교·안보" to "외교",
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
