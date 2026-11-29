package com.contentria.media.application.required

import com.contentria.media.domain.image.Media
import com.contentria.media.domain.video.Video
import org.springframework.data.repository.Repository
import java.time.Instant
import java.util.UUID

// 선언한 메서드만 노출하는 Spring Data 마커 리포지토리입니다 (docs/architecture/02-context-architecture.md, 리포지토리).
interface MediaRepository : Repository<Media, UUID> {
    fun save(media: Media): Media
    fun findById(id: UUID): Media?
    fun delete(media: Media)
    fun findByIdIn(ids: Collection<UUID>): List<Media>

    /** [Media] 엔티티에 선언된 동명의 NamedQuery와 매핑됩니다. */
    fun sumSizePreparedSince(uploaderId: UUID, since: Instant): Long
    fun findAttachedTo(postId: UUID): List<Media>
    fun findAttachedToAny(postIds: Collection<UUID>): List<Media>
    fun findExpiredUploadIds(createdBefore: Instant): List<UUID>
    fun findUnusedIds(unattachedBefore: Instant): List<UUID>
    fun findLockedById(id: UUID): Media?
}

interface VideoRepository : Repository<Video, UUID> {
    fun save(video: Video): Video
    fun findById(id: UUID): Video?
    fun delete(video: Video)

    /** [Video] 엔티티에 선언된 동명의 NamedQuery와 매핑됩니다. */
    fun findAttachedTo(postId: UUID): List<Video>
    fun findAttachedToAny(postIds: Collection<UUID>): List<Video>
    fun findStuckIds(startedBefore: Instant): List<UUID>
    fun findUnusedIds(unattachedBefore: Instant): List<UUID>
    fun findLockedById(id: UUID): Video?

    /** 버킷 알림이 전달한 원본 객체 키로 대상 영상을 조회합니다. */
    fun findByRawKey(rawKey: String): Video?
}
