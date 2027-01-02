package com.contentria.curation.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import kotlin.math.roundToInt

enum class AtsType {
    GREENHOUSE,
    ASHBY,
    LEVER,
    GREETING,
    GREETING_LINKS,
}

/**
 * 공개 채용 보드 API를 연동하는 테크 기업 메타데이터, 한국 오피스 위치 및 DART 재무 실적 정보입니다.
 */
@Entity
@Table(name = "job_company", schema = CurationSchema.NAME)
class JobCompany(
    @Id
    @Column(name = "slug", nullable = false, length = 64, updatable = false)
    val slug: String,

    @Column(name = "name_ko", nullable = false, length = 128)
    val nameKo: String,

    @Column(name = "name_en", nullable = false, length = 128)
    val nameEn: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "ats_type", nullable = false, length = 32)
    val atsType: AtsType,

    @Column(name = "board_slug", nullable = false, length = 128)
    val boardSlug: String,

    @Column(name = "office_region", nullable = false, length = 64)
    val officeRegion: String,

    @Column(name = "office_address", nullable = false, length = 255)
    val officeAddress: String,

    @Column(name = "latitude", nullable = false)
    val latitude: Double,

    @Column(name = "longitude", nullable = false)
    val longitude: Double,

    @Column(name = "careers_url", nullable = false, length = 512)
    val careersUrl: String,

    @Column(name = "is_active", nullable = false)
    val isActive: Boolean = true,

    @Column(name = "dart_corp_name", length = 128)
    val dartCorpName: String? = null,

    @Column(name = "dart_corp_code", length = 16)
    var dartCorpCode: String? = null,

    @Column(name = "fiscal_year")
    var fiscalYear: Int? = null,

    @Column(name = "revenue_krw")
    var revenueKrw: Long? = null,

    @Column(name = "prev_revenue_krw")
    var prevRevenueKrw: Long? = null,

    @Column(name = "operating_profit_krw")
    var operatingProfitKrw: Long? = null,

    @Column(name = "net_income_krw")
    var netIncomeKrw: Long? = null,

    @Column(name = "employee_count")
    var employeeCount: Int? = null,

    @Column(name = "avg_salary_krw")
    var avgSalaryKrw: Long? = null,

    @Column(name = "dart_audit_rcept_no", length = 20)
    var dartAuditRceptNo: String? = null,

    @Column(name = "dart_audit_report_name", length = 128)
    var dartAuditReportName: String? = null,

    @Column(name = "financials_updated_at")
    var financialsUpdatedAt: Instant? = null,
) {
    fun updateFinancials(
        corpCode: String,
        fiscalYear: Int?,
        revenueKrw: Long?,
        prevRevenueKrw: Long?,
        operatingProfitKrw: Long?,
        netIncomeKrw: Long?,
        employeeCount: Int?,
        avgSalaryKrw: Long?,
        auditRceptNo: String? = null,
        auditReportName: String? = null,
        updatedAt: Instant,
    ) {
        this.dartCorpCode = corpCode
        this.fiscalYear = fiscalYear
        this.revenueKrw = revenueKrw
        this.prevRevenueKrw = prevRevenueKrw
        this.operatingProfitKrw = operatingProfitKrw
        this.netIncomeKrw = netIncomeKrw
        this.employeeCount = employeeCount
        this.avgSalaryKrw = avgSalaryKrw
        this.dartAuditRceptNo = auditRceptNo
        this.dartAuditReportName = auditReportName
        this.financialsUpdatedAt = updatedAt
    }

    /** 전기 매출이 양수일 때 전년 대비 매출 증감률(%)을 소수 첫째 자리까지 계산합니다. */
    fun revenueGrowthPct(): Double? {
        val current = revenueKrw ?: return null
        val previous = prevRevenueKrw ?: return null
        if (previous <= 0L) return null
        val pct = ((current - previous).toDouble() / previous.toDouble()) * 100.0
        return (pct * 10.0).roundToInt() / 10.0
    }
}
