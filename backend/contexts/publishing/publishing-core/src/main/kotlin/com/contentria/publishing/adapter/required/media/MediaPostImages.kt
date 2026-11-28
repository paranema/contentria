package com.contentria.publishing.adapter.required.media

import com.contentria.media.api.PostImageAttachments
import com.contentria.media.api.PostVideoAttachments
import com.contentria.publishing.application.required.PostImages
import org.springframework.stereotype.Component
import java.util.UUID

/**
 * 미디어 컨텍스트와의 연동을 담당하는 변환 계층으로, 출판 컨텍스트에서 미디어를 참조하는 유일한 지점입니다.
 * 향후 미디어 컨텍스트가 별도 서비스로 분리되면 네트워크 호출을 수행하도록 이 클래스만 변경합니다.
 */
@Component
class MediaPostImages(
    private val attachments: PostImageAttachments,
    private val videos: PostVideoAttachments,
) : PostImages {

    override fun sync(postId: UUID, ownerId: UUID, imageUrls: List<String>) =
        attachments.syncPostImages(postId, ownerId, imageUrls)

    override fun syncVideo(postId: UUID, ownerId: UUID, videoId: UUID?) = videos.syncPostVideo(postId, ownerId, videoId)

    override fun release(postId: UUID) = attachments.releasePostImages(postId)
}
