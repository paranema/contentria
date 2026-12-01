package com.contentria.app.api.composition.post

import com.contentria.media.api.GetPostThumbnailsQuery
import com.contentria.media.api.GetPostVideosQuery
import com.contentria.media.api.PostVideo
import com.contentria.media.api.VideoState
import com.contentria.publishing.api.GetPostReferencesQuery
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/**
 * 출판의 공개 여부와 미디어의 영상·이미지 정보를 조합해 독자에게 제공합니다(docs/contexts/media/01-rules.md, 흐름 V4).
 */
@RestController
class PostVideoController(
    private val posts: GetPostReferencesQuery,
    private val videos: GetPostVideosQuery,
    private val thumbnails: GetPostThumbnailsQuery,
) {

    @GetMapping("/posts/{id}/video")
    fun video(@PathVariable id: UUID): ResponseEntity<Any> {
        // 임시저장 또는 비공개 글의 영상은 게시글과 동일하게 존재하지 않는 것으로 응답합니다.
        if (posts.getPosts(setOf(id))[id]?.isPublic != true) return notFound()
        val video: PostVideo = videos.videosOf(setOf(id))[id] ?: return notFound()
        return ResponseEntity.ok(video)
    }

    /**
     * 목록 화면 및 공유 미리보기 구성을 위해 최대 [MAX_IDS]개 공개 게시글의 대표 썸네일
     * (작성자 직접 지정 썸네일 우선 -> 영상 포스터 -> 본문 첫 이미지)과 영상 첨부·재생 시간 정보를 일괄 반환합니다.
     * 비공개·미존재 게시글은 결과에서 제외됩니다.
     */
    @GetMapping("/posts/media-previews")
    fun mediaPreviews(@RequestParam(required = false, defaultValue = "") ids: Set<UUID>): ResponseEntity<Any> {
        if (ids.size > MAX_IDS) {
            return ResponseEntity.badRequest()
                .body(mapOf("code" to "INVALID_REQUEST", "message" to "Ask for at most $MAX_IDS posts at once."))
        }
        if (ids.isEmpty()) return ResponseEntity.ok(emptyMap<UUID, PostMediaPreview>())

        val publicPosts = posts.getPosts(ids).filterValues { it.isPublic }
        if (publicPosts.isEmpty()) return ResponseEntity.ok(emptyMap<UUID, PostMediaPreview>())

        val publicIds = publicPosts.keys
        val preferredByPost = publicPosts.mapNotNull { (postId, ref) ->
            ref.thumbnailUrl?.let { postId to it }
        }.toMap()

        val videoByPost = videos.videosOf(publicIds)
        val thumbnailByPost = thumbnails.thumbnailsOf(publicIds, preferredByPost)

        val previews = publicIds.mapNotNull { postId ->
            val video = videoByPost[postId]
            val thumb = thumbnailByPost[postId]
            val customUrl = thumb?.customUrl
            val fallbackUrl = thumb?.fallbackUrl
            when {
                video != null && video.state == VideoState.COMPLETED ->
                    postId to PostMediaPreview(
                        thumbnailUrl = customUrl ?: video.posterUrl ?: fallbackUrl,
                        videoState = video.state,
                        videoDurationMs = video.durationMs,
                    )
                video != null && video.state == VideoState.TRANSCODING ->
                    postId to PostMediaPreview(
                        thumbnailUrl = customUrl ?: fallbackUrl,
                        videoState = video.state,
                        videoDurationMs = null,
                    )
                customUrl != null || fallbackUrl != null ->
                    postId to PostMediaPreview(
                        thumbnailUrl = customUrl ?: fallbackUrl,
                        videoState = null,
                        videoDurationMs = null,
                    )
                else -> null
            }
        }.toMap()

        return ResponseEntity.ok(previews)
    }

    private fun notFound(): ResponseEntity<Any> =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("code" to "VIDEO_NOT_FOUND", "message" to "The post has no video to show."))

    private companion object {
        const val MAX_IDS = 100
    }
}

data class PostMediaPreview(
    val thumbnailUrl: String?,
    val videoState: VideoState?,
    val videoDurationMs: Long?,
)
