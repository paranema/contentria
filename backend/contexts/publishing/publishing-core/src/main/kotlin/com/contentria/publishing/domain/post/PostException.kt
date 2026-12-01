package com.contentria.publishing.domain.post

import com.contentria.shared.exception.DomainException

sealed class PostException(message: String) : DomainException(message) {

    class InvalidTitle :
        PostException("A post title is 1-${Post.TITLE_MAX_LENGTH} characters")

    class InvalidBody(length: Int) :
        PostException("A post body is at most ${Post.BODY_MAX_LENGTH} characters, was $length")

    class InvalidSummary(length: Int) :
        PostException("A post summary is at most ${PostSummary.MAX_LENGTH} characters, was $length")

    class InvalidSlug(value: String) :
        PostException("Not a usable post slug: $value")

    class InvalidThumbnailUrl :
        PostException("Not a usable post thumbnail URL")

    /** 현재 상태에서 허용되지 않는 상태 전이를 시도했을 때 발생합니다 (01-rules, 흐름 4). */
    class StatusTransitionNotAllowed(from: PostStatus, action: String) :
        PostException("A $from post cannot $action")

    /** 임시 저장 상태가 아닌 게시글에서 제목 변경에 따른 슬러그 자동 갱신을 시도했을 때 발생합니다 (01-rules, 글 slug). */
    class SlugFollowsTitleOnlyInDraft :
        PostException("A published post's slug changes only when the author changes it")

    /** 관리자에 의해 비공개 처리된 게시글을 작성자가 직접 다시 공개하려 했을 때 발생합니다. */
    class HiddenByAdmin :
        PostException("A post hidden by an administrator cannot be republished by the author")
}
