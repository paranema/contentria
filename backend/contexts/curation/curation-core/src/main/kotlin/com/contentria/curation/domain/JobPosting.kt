package com.contentria.curation.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/**
 * 테크 기업의 진행 중(또는 마감된) 엔지니어링 채용 공고 항목입니다.
 */
@Entity
@Table(name = "job_posting", schema = CurationSchema.NAME)
class JobPosting(
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = UUID.randomUUID(),

    @Column(name = "company_slug", nullable = false, length = 64, updatable = false)
    val companySlug: String,

    @Column(name = "external_id", nullable = false, length = 128, updatable = false)
    val externalId: String,

    @Column(name = "title", nullable = false, columnDefinition = "TEXT")
    var title: String,

    @Column(name = "department", nullable = false, length = 128)
    var department: String,

    @Column(name = "job_family", nullable = false, length = 32)
    var jobFamily: String,

    @Column(name = "career_level", nullable = false, length = 32)
    var careerLevel: String = "",

    @Column(name = "career_label", nullable = false, length = 32)
    var careerLabel: String = "",

    @Column(name = "location_raw", nullable = false, length = 255)
    var locationRaw: String,

    @Column(name = "apply_url", nullable = false, length = 1024)
    var applyUrl: String,

    @Column(name = "tech_tags", nullable = false, columnDefinition = "TEXT")
    var techTags: String,

    @Column(name = "problem_ko", columnDefinition = "TEXT")
    var problemKo: String? = null,

    @Column(name = "role_ko", columnDefinition = "TEXT")
    var roleKo: String? = null,

    @Column(name = "expectations_ko", columnDefinition = "TEXT")
    var expectationsKo: String? = null,

    @Column(name = "blog_topic_ko", columnDefinition = "TEXT")
    var blogTopicKo: String? = null,

    @Column(name = "jd_analyzed_at")
    var jdAnalyzedAt: Instant? = null,

    @Column(name = "published_at")
    var publishedAt: Instant?,

    @Column(name = "last_seen_at", nullable = false)
    var lastSeenAt: Instant,

    @Column(name = "is_open", nullable = false)
    var isOpen: Boolean = true,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant,
) {
    fun techTagList(): List<String> =
        techTags.split(',').map(String::trim).filter(String::isNotEmpty)

    fun expectationList(): List<String> =
        expectationsKo.orEmpty().split('\n').map(String::trim).filter(String::isNotEmpty)

    fun applyJdAnalysis(
        problemKo: String,
        roleKo: String?,
        expectations: List<String>,
        blogTopicKo: String?,
        careerLevel: String?,
        careerLabel: String?,
        analyzedAt: Instant,
    ) {
        this.problemKo = problemKo
        this.roleKo = roleKo
        this.expectationsKo = expectations
            .map(String::trim)
            .filter(String::isNotEmpty)
            .take(3)
            .joinToString("\n")
            .takeIf(String::isNotEmpty)
        this.blogTopicKo = blogTopicKo
        if (this.careerLevel.isBlank() && !careerLevel.isNullOrBlank()) {
            this.careerLevel = careerLevel.take(32)
        }
        val candidateLabel = careerLabel?.trim().orEmpty()
        if (candidateLabel.isNotBlank() && shouldUpgradeCareerLabel(this.careerLabel, candidateLabel)) {
            this.careerLabel = candidateLabel.take(32)
        }
        this.jdAnalyzedAt = analyzedAt
    }

    fun refresh(
        title: String,
        department: String,
        jobFamily: String,
        careerLevel: String,
        careerLabel: String,
        locationRaw: String,
        applyUrl: String,
        techTags: List<String>,
        publishedAt: Instant?,
        now: Instant,
    ) {
        this.title = title
        this.department = department.take(128)
        this.jobFamily = jobFamily
        if (careerLevel.isNotBlank()) {
            this.careerLevel = careerLevel.take(32)
        }
        val candidateLabel = careerLabel.trim()
        if (candidateLabel.isNotBlank() && !isDowngradingSpecificCareerLabel(this.careerLabel, candidateLabel)) {
            this.careerLabel = candidateLabel.take(32)
        }
        this.locationRaw = locationRaw.take(255)
        this.applyUrl = applyUrl.take(1024)
        this.techTags = serializeTechTags(techTags)
        this.publishedAt = publishedAt ?: this.publishedAt
        this.lastSeenAt = now
        this.isOpen = true
    }

    private fun shouldUpgradeCareerLabel(current: String, candidate: String): Boolean =
        current.isBlank() || (current == GENERIC_EXPERIENCED_LABEL && candidate != GENERIC_EXPERIENCED_LABEL && candidate.any(Char::isDigit))

    private fun isDowngradingSpecificCareerLabel(current: String, candidate: String): Boolean =
        current.any(Char::isDigit) && candidate == GENERIC_EXPERIENCED_LABEL

    fun markClosed() {
        this.isOpen = false
    }

    companion object {
        private const val GENERIC_EXPERIENCED_LABEL = "경력"

        val ALLOWED_FAMILIES: List<String> = listOf(
            "백엔드",
            "프론트엔드",
            "AI",
            "데이터",
            "인프라",
            "모바일",
            "임베디드",
            "하드웨어",
            "보안",
            "QA",
            "기타",
        )

        fun serializeTechTags(tags: List<String>): String =
            tags.map(String::trim).filter(String::isNotEmpty).distinct().take(4).joinToString(",")
    }
}
