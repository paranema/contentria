package com.contentria.publishing.adapter.provided.web

import com.contentria.publishing.application.provided.GetPublishedPostsQuery
import com.contentria.publishing.application.provided.PostPage
import com.contentria.publishing.application.provided.PublishedPostLookup
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.support.ServletUriComponentsBuilder
import java.util.UUID

/**
 * 로그인 여부와 무관하게 독자에게 공개된 게시글을 조회하는 컨트롤러입니다.
 * 호스트 필터 체인에서 열어 둔 `GET /blogs/` 및 `GET /posts` 경로 하위에 위치하며, 임시 저장 글이나 비공개 글은 반환하지 않습니다.
 */
@RestController
class PublicPostController(private val published: GetPublishedPostsQuery) {

    @GetMapping("/blogs/{slug}/posts")
    fun inBlog(
        @PathVariable slug: String,
        @RequestParam(required = false) category: String?,
        @RequestParam(defaultValue = "0") page: Int,
    ): PostPage = published.inBlog(slug, category, page)

    /** `?ids=a,b` 형태로 최대 100개의 게시글 제목을 조회하며, 공개 상태인 게시글만 반환합니다. */
    @GetMapping("/posts/titles")
    fun titles(@RequestParam ids: Set<UUID>): ResponseEntity<Any> {
        if (ids.size > MAX_IDS) return ResponseEntity.badRequest().body(ErrorResponse("INVALID_REQUEST", "Ask for at most $MAX_IDS posts at once."))
        return ResponseEntity.ok(published.titles(ids))
    }

    @GetMapping("/posts")
    fun recent(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "false") hasVideo: Boolean,
    ): PostPage = published.recent(page, hasVideo)

    /**
     * 이전 슬러그로 요청하면 `Location` 헤더에 현재 주소를 담아 301로 응답하며,
     * 자체 라우팅을 수행하는 프론트엔드를 위해 응답 본문에도 이동 정보를 함께 담습니다 (01-rules, 글 slug, 옛 slug).
     */
    @GetMapping("/blogs/{slug}/posts/{postSlug}")
    fun post(@PathVariable slug: String, @PathVariable postSlug: String): ResponseEntity<Any> =
        when (val lookup = published.find(slug, postSlug)) {
            null -> ResponseEntity.status(HttpStatus.NOT_FOUND).body(ErrorResponse("POST_NOT_FOUND", "No such post."))
            is PublishedPostLookup.Found -> ResponseEntity.ok(lookup.post)
            is PublishedPostLookup.Moved -> ResponseEntity.status(HttpStatus.MOVED_PERMANENTLY)
                .header(HttpHeaders.LOCATION, currentAddress(lookup))
                .body(lookup)
        }

    private companion object {
        const val MAX_IDS = 100
    }

    private fun currentAddress(moved: PublishedPostLookup.Moved): String =
        ServletUriComponentsBuilder.fromCurrentContextPath()
            .path("/blogs/{blog}/posts/{post}")
            .buildAndExpand(moved.blogSlug, moved.currentSlug)
            .encode()
            .toUriString()
}
