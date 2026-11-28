package com.contentria.notification.domain.notification

/** 알림의 종류를 나타냅니다 (docs/contexts/notification/01-rules.md, 알림 종류). */
enum class NotificationKind {

    /** 구독 중인 블로그에 새 글이 발행되었음을 알립니다. */
    NEW_POST,

    /** 수신자의 게시글에 댓글이나 답글이 달렸음을 알립니다. */
    COMMENT_ON_POST,

    /** 수신자의 댓글에 답글이 달렸음을 알립니다. */
    REPLY_TO_COMMENT,
}
