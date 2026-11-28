package com.contentria.member.adapter.provided.web

import com.contentria.member.application.provided.GetPublicProfilesQuery
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/**
 * 로그인 여부와 관계없이 누구나 조회할 수 있는 공개 프로필 엔드포인트입니다 (`docs/contexts/member/01-rules.md`, 흐름 5, 공개 범위).
 * 게시글이나 댓글마다 개별 호출하지 않도록 화면에 표시할 작성자 ID 목록(`?ids=a,b,c`)을 한 번에 조회합니다.
 */
@RestController
@RequestMapping("/members/profiles")
class PublicProfileController(private val profiles: GetPublicProfilesQuery) {

    @GetMapping
    fun get(@RequestParam ids: Set<UUID>): ResponseEntity<Any> {
        if (ids.size > MAX_IDS) {
            return ResponseEntity.badRequest().body(ErrorResponse("INVALID_REQUEST", "Ask for at most $MAX_IDS members at once."))
        }
        return ResponseEntity.ok(profiles.get(ids))
    }

    private companion object {
        /** 한 페이지의 게시글이나 댓글에 등장하는 작성자 수를 충분히 수용하는 최대 조회 개수입니다. */
        const val MAX_IDS = 100
    }
}
