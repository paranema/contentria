package com.contentria.interaction.domain.comment

import com.contentria.shared.exception.DomainException

sealed class CommentException(message: String) : DomainException(message) {

    class InvalidBody :
        CommentException("A comment is 1-${Comment.BODY_MAX_LENGTH} characters")

    /** 작성자가 아닌 회원이 댓글을 수정하거나 삭제하려 할 때 발생합니다 (01-rules 흐름 4의 1번). */
    class NotAuthor :
        CommentException("Only the comment's author can change it")

    /** 답글에 다시 답글을 작성하려 할 때 발생합니다 (01-rules 흐름 3의 4번). */
    class ReplyToReply :
        CommentException("A reply cannot be replied to")

    /** 이미 삭제되어 자리만 남은 댓글에 답글을 달거나 변경하려 할 때 발생합니다 (01-rules 흐름 3의 5번, 흐름 4의 2번). */
    class Removed :
        CommentException("The comment was deleted; only its place remains")
}
