package com.contentria.publishing.domain.post

/** 작성자가 입력한 게시글 제목, 본문, 요약 정보입니다. 게시글 엔티티에 반영될 때 유효성을 검증합니다. */
data class PostContent(val title: String, val body: String, val summary: PostSummary)
