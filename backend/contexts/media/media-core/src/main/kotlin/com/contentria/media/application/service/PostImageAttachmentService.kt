package com.contentria.media.application.service

import com.contentria.media.api.PostImageAttachments
import com.contentria.media.application.required.MediaRepository
import com.contentria.media.application.required.VideoRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

/** 게시글과 이미지의 첨부 관계를 동기화하고 해제합니다 (`docs/contexts/media/01-rules.md`, 흐름 3, 4). 첨부 가능 여부는 각 이미지 엔티티가 스스로 판단하며, 게시글 삭제 시에는 첨부된 영상 연결도 함께 해제합니다. */
@Service
class PostImageAttachmentService(
    private val media: MediaRepository,
    private val videos: VideoRepository,
    private val addresses: ImageAddresses,
    private val clock: Clock,
) : PostImageAttachments {

    @Transactional
    override fun syncPostImages(postId: UUID, ownerId: UUID, imageUrls: Collection<String>) {
        val wanted = imageUrls.mapNotNull(addresses::mediaIdOf).toSet()
        val now = clock.instant()
        if (wanted.isNotEmpty()) media.findByIdIn(wanted).forEach { it.attachTo(postId, ownerId) }
        media.findAttachedTo(postId).filter { it.id !in wanted }.forEach { it.detachFrom(postId, now) }
    }

    @Transactional
    override fun releasePostImages(postId: UUID) {
        val now = clock.instant()
        media.findAttachedTo(postId).forEach { it.detachFrom(postId, now) }
        videos.findAttachedTo(postId).forEach { it.detachFrom(postId, now) }
    }
}
