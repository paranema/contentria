package com.contentria.media.application.required

import com.contentria.media.domain.image.ThumbnailGenerationLog
import org.springframework.data.repository.Repository
import java.time.Instant
import java.util.UUID

/** 외부 이미지 생성 모델로부터 대표 썸네일 PNG 바이트를 생성하는 아웃바운드 포트입니다. */
interface ThumbnailGenerator {

    val isEnabled: Boolean

    /** 성공 시 PNG 이미지 바이트 배열을 반환하며, 생성에 실패하면 `null`을 반환합니다. */
    fun generatePng(title: String, summary: String?): ByteArray?
}

interface ThumbnailGenerationLogRepository : Repository<ThumbnailGenerationLog, UUID> {
    fun save(log: ThumbnailGenerationLog): ThumbnailGenerationLog

    /** [ThumbnailGenerationLog] 엔티티에 선언된 동명의 NamedQuery와 매핑됩니다. */
    fun countSince(accountId: UUID, since: Instant): Long
}
