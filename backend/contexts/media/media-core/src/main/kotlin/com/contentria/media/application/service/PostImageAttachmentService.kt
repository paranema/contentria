package com.contentria.media.application.service

import com.contentria.media.api.GetPostThumbnailsQuery
import com.contentria.media.api.PostImageAttachments
import com.contentria.media.api.PostThumbnail
import com.contentria.media.application.required.MediaRepository
import com.contentria.media.application.required.VideoRepository
import com.contentria.media.domain.image.Media
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

/** 게시글과 이미지의 첨부 관계를 동기화·해제하고 대표 썸네일 주소를 조회합니다 (`docs/contexts/media/01-rules.md`, 흐름 3, 4). */
@Service
class PostImageAttachmentService(
    private val media: MediaRepository,
    private val videos: VideoRepository,
    private val addresses: ImageAddresses,
    private val clock: Clock,
) : PostImageAttachments, GetPostThumbnailsQuery {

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

    @Transactional(readOnly = true)
    override fun thumbnailsOf(
        postIds: Set<UUID>,
        preferredUrls: Map<UUID, String>,
    ): Map<UUID, PostThumbnail> {
        if (postIds.isEmpty()) return emptyMap()
        val ready = media.findAttachedToAny(postIds)
            .filter(Media::isReady)
            .sortedWith(compareBy(Media::createdAt, Media::id))
        val readyById = ready.associateBy(Media::id)

        return postIds.mapNotNull { postId ->
            val customMedia = preferredUrls[postId]
                ?.let(addresses::mediaIdOf)
                ?.let(readyById::get)
                ?.takeIf { postId in it.attachedPostIds }
            val fallbackMedia = ready.firstOrNull { postId in it.attachedPostIds }

            if (customMedia == null && fallbackMedia == null) {
                null
            } else {
                postId to PostThumbnail(
                    customUrl = customMedia?.let(addresses::urlOf),
                    fallbackUrl = fallbackMedia?.let(addresses::urlOf),
                )
            }
        }.toMap()
    }
}
