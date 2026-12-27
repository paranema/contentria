package com.contentria.curation.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table

enum class AtsType {
    GREENHOUSE,
    ASHBY,
    LEVER,
    GREETING,
    GREETING_LINKS,
}

/**
 * 공개 채용 보드 API를 연동하는 테크 기업 메타데이터 및 한국 오피스 위치 정보입니다.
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
)
