package com.contentria.media.domain.image

import com.contentria.media.domain.MediaSchema
import com.contentria.shared.id.Ids
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.NamedQuery
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/**
 * 회원별 일일 AI 썸네일 생성 횟수를 집계하기 위한 불변 로그 엔티티입니다.
 * 생성된 이미지를 삭제하더라도 일일 한도를 우회할 수 없도록 `media` 테이블과 분리해 기록합니다.
 */
@Entity
@NamedQuery(
    name = "ThumbnailGenerationLog.countSince",
    query = "select count(l) from ThumbnailGenerationLog l where l.accountId = ?1 and l.createdAt >= ?2",
)
@Table(name = "thumbnail_generation_logs", schema = MediaSchema.NAME)
class ThumbnailGenerationLog private constructor(
    id: UUID,
    accountId: UUID,
    createdAt: Instant,
) {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    @Column(name = "account_id", nullable = false, updatable = false)
    val accountId: UUID = accountId

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = createdAt

    override fun equals(other: Any?): Boolean =
        this === other || (other is ThumbnailGenerationLog && id == other.id)

    override fun hashCode(): Int = id.hashCode()

    companion object {
        fun record(accountId: UUID, at: Instant): ThumbnailGenerationLog =
            ThumbnailGenerationLog(Ids.newId(), accountId, at)
    }
}
