package com.contentria.app.api.composition.post

import com.contentria.media.api.GetPostVideosQuery
import com.contentria.media.api.PostVideo
import com.contentria.publishing.api.GetPostReferencesQuery
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/**
 * 출판의 공개 여부와 미디어의 재생 정보를 조합해 게시글 영상을 제공합니다(docs/contexts/media/01-rules.md, 흐름 V4).
 */
@RestController
class PostVideoController(
    private val posts: GetPostReferencesQuery,
    private val videos: GetPostVideosQuery,
) {

    @GetMapping("/posts/{id}/video")
    fun video(@PathVariable id: UUID): ResponseEntity<Any> {
        // 임시저장 또는 비공개 글의 영상은 게시글과 동일하게 존재하지 않는 것으로 응답합니다.
        if (posts.getPosts(setOf(id))[id]?.isPublic != true) return notFound()
        val video: PostVideo = videos.videosOf(setOf(id))[id] ?: return notFound()
        return ResponseEntity.ok(video)
    }

    private fun notFound(): ResponseEntity<Any> =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("code" to "VIDEO_NOT_FOUND", "message" to "The post has no video to show."))
}
