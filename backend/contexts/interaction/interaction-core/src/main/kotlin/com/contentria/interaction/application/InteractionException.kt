package com.contentria.interaction.application

import com.contentria.shared.exception.DomainException

/** 단일 애그리거트가 아니라 유스케이스 수준에서 판별하는 예외입니다. */
sealed class InteractionException(message: String) : DomainException(message) {

    /** 계정이 활성 상태가 아니거나 member 컨텍스트에 존재하지 않을 때 발생합니다 (01-rules 전제 4). */
    class NotAllowed :
        InteractionException("This account cannot interact")

    class BlogNotFound :
        InteractionException("No blog has this address")

    /** 게시글이 없거나 독자에게 공개되지 않은 상태일 때 동일하게 발생합니다 (01-rules 흐름 2의 2번). */
    class PostNotFound :
        InteractionException("No such post")

    /** 자신의 블로그를 구독하려 할 때 발생합니다 (01-rules 흐름 1의 3번). */
    class OwnBlog :
        InteractionException("A blog's owner does not subscribe to it")

    /** 자신의 게시글에 좋아요를 누르려 할 때 발생합니다 (01-rules 흐름 2의 3번). */
    class OwnPost :
        InteractionException("A post's owner does not like it")

    class CommentNotFound :
        InteractionException("No such comment")

    /** 답글 대상 댓글이 존재하지 않거나 다른 게시글의 댓글일 때 발생합니다 (01-rules 흐름 3의 3번). */
    class InvalidParent :
        InteractionException("The comment replied to is not on this post")

    class InvalidCursor :
        InteractionException("Not a page cursor")
}
