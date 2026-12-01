package com.contentria.publishing.application.service

import com.contentria.publishing.application.provided.PublishingUseCaseException
import com.contentria.publishing.application.required.MarkdownImages
import com.contentria.publishing.application.required.PostImages
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.util.UUID

/**
 * 게시글에 포함된 이미지 및 영상 참조를 관리합니다 (docs/architecture/03-context-integration.md, 글 저장과 이미지 연결).
 * 저장 전에 이미지 개수 한도를 검증하고, 저장 후에 미디어 컨텍스트에 동기화합니다.
 * 미디어 동기화 실패가 게시글 저장을 롤백시키지 않으며, 다음 저장 시 보정되거나 미디어 정리 작업에서 회수됩니다.
 */
@Component
class PostImageLinks(
    private val markdown: MarkdownImages,
    private val images: PostImages,
) {

    private val log = LoggerFactory.getLogger(javaClass)

    /** 외부 사이트 이미지를 포함하여 본문에 노출되는 모든 이미지 수가 허용 한도 이내인지 검증합니다 (01-rules, 처음 정하는 값). */
    fun requireWithinLimit(body: String) {
        if (markdown.urlsIn(body).size > MAX_IMAGES) throw PublishingUseCaseException.TooManyImages()
    }

    /** 한쪽이 실패하더라도 다른 쪽은 완료되도록 본문·대표 썸네일 이미지와 첨부 영상([videoId])을 각각 독립적으로 동기화합니다. */
    fun afterSave(
        postId: UUID,
        ownerId: UUID,
        body: String,
        videoId: UUID? = null,
        thumbnailUrl: String? = null,
    ) {
        val imageUrls = buildList {
            addAll(markdown.urlsIn(body))
            thumbnailUrl?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
        }.distinct()
        quietly(postId) { images.sync(postId, ownerId, imageUrls) }
        quietly(postId) { images.syncVideo(postId, ownerId, videoId) }
    }

    fun afterDelete(postId: UUID) = quietly(postId) { images.release(postId) }

    private fun quietly(postId: UUID, call: () -> Unit) {
        try {
            call()
        } catch (e: RuntimeException) {
            log.warn("Images of post {} not brought in line with media; the next save does it", postId, e)
        }
    }

    companion object {
        const val MAX_IMAGES = 20
    }
}
