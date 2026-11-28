package com.contentria.publishing.application.required

import java.util.UUID

/** 마크다운 본문에 등장하는 이미지 주소 목록을 중복을 포함하여 순서대로 추출합니다. */
interface MarkdownImages {
    fun urlsIn(markdown: String): List<String>
}

/**
 * 게시글이 사용하는 이미지 및 첨부 영상 정보를 미디어 컨텍스트에 동기화하는 포트입니다 (docs/contexts/media/02-implementation.md, 다른 컨텍스트와의 관계).
 * 게시글 트랜잭션이 커밋된 이후에 호출됩니다.
 */
interface PostImages {
    fun sync(postId: UUID, ownerId: UUID, imageUrls: List<String>)

    /** 게시글에 첨부된 영상을 동기화하며, 첨부 영상이 없으면 null을 전달합니다 (01-rules, 첨부 영상). */
    fun syncVideo(postId: UUID, ownerId: UUID, videoId: UUID?)

    /** 게시글 삭제 시 연결된 이미지와 영상의 참조를 해제합니다. */
    fun release(postId: UUID)
}
